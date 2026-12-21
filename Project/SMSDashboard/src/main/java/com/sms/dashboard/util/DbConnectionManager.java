package com.sms.dashboard.util;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reads db.properties (environment variables win) and hands out JDBC connections.
 * Connections are opened with DriverManager and kept in a small pool (db.pool.size, default 10; 0 disables pooling).
 * Callers keep using try-with-resources: close() on a pooled connection returns it to the pool instead of closing it.
 */
public final class DbConnectionManager {
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = DbConnectionManager.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) PROPS.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
        try {
            Class.forName(get("db.driver", "com.mysql.cj.jdbc.Driver"));
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static final int POOL_SIZE = Math.max(0, getInt("db.pool.size", 10));
    private static final Semaphore PERMITS = new Semaphore(Math.max(1, POOL_SIZE));
    private static final BlockingQueue<Connection> IDLE = new LinkedBlockingQueue<>();

    private DbConnectionManager() {}

    /** Key "db.url" can be overridden by environment variable DB_URL. */
    public static String get(String key, String def) {
        String env = System.getenv(key.toUpperCase().replace('.', '_'));
        if (env != null && !env.isBlank()) return env.trim();
        String v = PROPS.getProperty(key);
        return (v == null || v.isBlank()) ? def : v.trim();
    }

    public static boolean getBoolean(String key, boolean def) {
        return Boolean.parseBoolean(get(key, String.valueOf(def)));
    }

    public static int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static Connection open() throws SQLException {
        return DriverManager.getConnection(
                get("db.url", "jdbc:mysql://localhost:3306/sms_dashboard"),
                get("db.username", "root"),
                get("db.password", ""));
    }

    /** Borrow a connection; always close it (try-with-resources) to give it back. */
    public static Connection getConnection() throws SQLException {
        if (POOL_SIZE == 0) return open();
        try {
            if (!PERMITS.tryAcquire(15, TimeUnit.SECONDS))
                throw new SQLException("Connection pool exhausted (db.pool.size=" + POOL_SIZE + ")");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrupted while waiting for a database connection", e);
        }
        try {
            Connection real = IDLE.poll();
            while (real != null && !isUsable(real)) {
                closeQuietly(real);
                real = IDLE.poll();
            }
            if (real == null) real = open();
            return wrap(real);
        } catch (SQLException | RuntimeException e) {
            PERMITS.release();
            throw e;
        }
    }

    private static Connection wrap(Connection real) {
        AtomicBoolean closed = new AtomicBoolean(false);
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[] {Connection.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("close".equals(name)) {
                        if (closed.compareAndSet(false, true)) release(real);
                        return null;
                    }
                    if ("isClosed".equals(name)) return closed.get() || real.isClosed();
                    if (closed.get()) throw new SQLException("Connection is already closed");
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                });
    }

    /** Resets any unfinished transaction, then returns the connection to the pool. */
    private static void release(Connection real) {
        try {
            if (!real.getAutoCommit()) {
                real.rollback();
                real.setAutoCommit(true);
            }
            IDLE.offer(real);
        } catch (SQLException e) {
            closeQuietly(real);
        } finally {
            PERMITS.release();
        }
    }

    private static boolean isUsable(Connection c) {
        try {
            return !c.isClosed() && c.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    private static void closeQuietly(Connection c) {
        try {
            c.close();
        } catch (SQLException ignored) {
            // nothing to do
        }
    }

    /** Closes all idle pooled connections (called when the application stops). */
    public static void shutdown() {
        Connection c;
        while ((c = IDLE.poll()) != null) closeQuietly(c);
    }
}
