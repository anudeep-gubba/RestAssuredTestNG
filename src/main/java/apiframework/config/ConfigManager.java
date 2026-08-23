package apiframework.config;

import apiframework.exceptions.ApiFrameworkException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized configuration. Loads {@code &lt;config.dir&gt;/&lt;env&gt;.properties} from the
 * classpath once per JVM and exposes it as immutable, thread-safe lookups.
 *
 * <p>Environment is never hardcoded in test code — select it with
 * {@code -Denv=qa|staging|prod} (defaults to {@code qa}).</p>
 *
 * <p>This class knows nothing about any particular project: {@code config.dir}
 * (default {@code config}) points at whichever classpath folder holds the
 * properties files, so an application module can keep its own environment
 * config alongside its test code (e.g. {@code -Dconfig.dir=applicationeventhub/config})
 * without touching this framework.</p>
 */
public final class ConfigManager {

    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);
    private static final ConfigManager INSTANCE = new ConfigManager();

    private final Environment environment;
    private final String configDir;
    private final Properties properties;

    private ConfigManager() {
        this.environment = Environment.fromString(System.getProperty("env"));
        this.configDir = System.getProperty("config.dir", "config");
        this.properties = load(environment);
        log.info("Loaded configuration for environment [{}] from [{}] -> baseUrl={}", environment, configDir, getBaseUrl());
    }

    public static ConfigManager getInstance() {
        return INSTANCE;
    }

    private Properties load(Environment env) {
        String resource = configDir + "/" + env.propertiesFileName();
        Properties props = new Properties();
        try (InputStream in = ConfigManager.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new ApiFrameworkException("Configuration file not found on classpath: " + resource
                        + " (set -Dconfig.dir=<folder> if your project keeps config elsewhere)");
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

    public String getReportTitle() {
        return get("report.title", "API Automation Report");
    }

    public String getReportName() {
        return get("report.name", "API Automation Framework");
    }

    /**
     * {@code true} (default, matching historical behavior) always writes
     * {@code reports/index.html}, so every run replaces the last one — simplest when
     * each run's report is already archived elsewhere (e.g. uploaded as a CI artifact).
     * {@code false} gives each run its own timestamped file instead, so a developer
     * iterating locally can keep several runs' reports side by side to compare rather than
     * the next run silently erasing the last one.
     */
    public boolean overwriteReport() {
        return getBoolean("report.overwrite", true);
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
