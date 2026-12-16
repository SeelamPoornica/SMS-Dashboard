package in.nic.sms.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/** Loaded once. Order: system property, environment variable, classpath properties. */
public final class AppConfig {
    private static final AppConfig INSTANCE = new AppConfig();
    private final Properties props = new Properties();

    private AppConfig() {
        load("application.properties");
        load("db.properties");
    }

    private void load(String name) {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(name)) {
            if (in != null) {
                props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + name, e);
        }
    }

    public static AppConfig get() {
        return INSTANCE;
    }

    public String value(String key, String def) {
        String v = System.getProperty(key);
        if (v == null) v = System.getenv(key);
        if (v == null) v = System.getenv(key.replace('.', '_').toUpperCase(Locale.ROOT));
        if (v == null) v = props.getProperty(key);
        return v == null ? def : v.trim();
    }

    public int intValue(String key, int def) {
        try {
            return Integer.parseInt(value(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
