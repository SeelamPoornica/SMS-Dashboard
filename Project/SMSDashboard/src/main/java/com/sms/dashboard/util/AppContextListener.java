package com.sms.dashboard.util;

import java.sql.Driver;
import java.sql.DriverManager;
import java.util.Collections;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import com.sms.dashboard.service.SmsService;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Starts a background worker that dispatches 'inqueue' messages, and shuts everything down cleanly. */
@WebListener
public class AppContextListener implements ServletContextListener {

    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        int seconds = Math.max(10, DbConnectionManager.getInt("queue.worker.seconds", 60));
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "sms-queue-worker");
            t.setDaemon(true);
            return t;
        });
        SmsService service = new SmsService();
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                int n = service.processQueue();
                if (n > 0) ctx.log("SMS queue worker processed " + n + " message(s)");
            } catch (Throwable t) { // never let the scheduled task die
                ctx.log("SMS queue worker error: " + t, t);
            }
        }, 30, seconds, TimeUnit.SECONDS);
        ctx.log("SMSDashboard started; queue worker every " + seconds + "s");
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        if (scheduler != null) scheduler.shutdownNow();
        DbConnectionManager.shutdown();
        ClassLoader cl = getClass().getClassLoader();
        for (Driver d : Collections.list(DriverManager.getDrivers())) {
            if (d.getClass().getClassLoader() == cl) {
                try {
                    DriverManager.deregisterDriver(d);
                } catch (Exception ignored) {
                    // nothing more to do on shutdown
                }
            }
        }
    }
}
