package scheduler;

import in.nic.sms.config.AppConfig;
import in.nic.sms.dao.SmsReportDao;
import in.nic.sms.dao.db.DataSourceProvider;
import in.nic.sms.service.SmsDispatchService;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SmsSchedulerListener implements ServletContextListener {
    private static final Logger LOG = Logger.getLogger(SmsSchedulerListener.class.getName());
    private ScheduledExecutorService executor;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        DataSourceProvider.get();
        SmsDispatchService service = new SmsDispatchService();
        SmsReportDao dao = new SmsReportDao();
        int every = Math.max(1, AppConfig.get().intValue("sms.worker.interval.seconds", 10));
        executor = Executors.newSingleThreadScheduledExecutor(r -> new Thread(r, "sms-worker"));
        executor.scheduleWithFixedDelay(() -> {
            try {
                dao.releaseStale();
                service.processQueue();
            } catch (RuntimeException e) {
                // Must not propagate: that would cancel all future runs
                LOG.log(Level.WARNING, "SMS worker run failed", e);
            }
        }, 5, every, TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (executor != null) {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(35, TimeUnit.SECONDS)) executor.shutdownNow();
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
        DataSourceProvider.close();
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver d = drivers.nextElement();
            if (d.getClass().getClassLoader() == getClass().getClassLoader()) {
                try {
                    DriverManager.deregisterDriver(d);
                } catch (SQLException e) {
                    LOG.log(Level.WARNING, "Driver deregistration failed", e);
                }
            }
        }
    }
}
