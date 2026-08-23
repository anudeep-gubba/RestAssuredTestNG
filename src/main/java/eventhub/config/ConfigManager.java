package eventhub.config;

import eventhub.exceptions.ApiFrameworkException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized configuration. Loads {@code config/&lt;env&gt;.properties} from the
 * classpath once per JVM and exposes it as immutable, thread-safe lookups.
 *
 * <p>Environment is never hardcoded in test code — select it with
 * {@code -Denv=qa|staging|prod} (defaults to {@code qa}).</p>
 */
public final class ConfigManager {

    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);
    private static final ConfigManager INSTANCE = new ConfigManager();

    private final Environment environment;
    private final Properties properties;

    private ConfigManager() {
        this.environment = Environment.fromString(System.getProperty("env"));
        this.properties = load(environment);
        log.info("Loaded configuration for environment [{}] -> baseUrl={}", environment, getBaseUrl());
    }

    public static ConfigManager getInstance() {
        return INSTANCE;
    }

    private Properties load(Environment env) {
        String resource = "config/" + env.propertiesFileName();
        Properties props = new Properties();
        try (InputStream in = ConfigManager.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new ApiFrameworkException("Configuration file not found on classpath: " + resource);
            }
            props.load(in);
        } catch (IOException e) {
            throw new ApiFrameworkException("Failed to read configuration file: " + resource, e);
        }
        return props;
    }

    public Environment getEnvironment() {
        return environment;
    }

    public String getBaseUrl() {
        return get("base.url");
    }

    public int getRequestTimeoutMs() {
        return getInt("request.timeout.ms", 15000);
    }

    public int getRetryCount() {
        return getInt("retry.count", 0);
    }

    public long getRetryDelayMs() {
        return getInt("retry.delay.ms", 500);
    }

    public boolean logRequestBody() {
        return getBoolean("log.request.body", true);
    }

    public boolean logResponseBody() {
        return getBoolean("log.response.body", true);
    }

    public String get(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new ApiFrameworkException("Missing required config key [" + key + "] for environment [" + environment + "]");
        }
        return value;
    }

    public String get(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    private int getInt(String key, int defaultValue) {
        String value = properties.getProperty(key);
        return value == null ? defaultValue : Integer.parseInt(value.trim());
    }

    private boolean getBoolean(String key, boolean defaultValue) {
        String value = properties.getProperty(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value.trim());
    }
}
