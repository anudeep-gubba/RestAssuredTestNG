package org.api.config;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.Map;

public class FrameworkConfig {

    private static Map<String, Object> config;

    static {
        loadConfig();
    }

    private static void loadConfig() {
        Yaml yaml = new Yaml();
        InputStream is = FrameworkConfig.class
                .getClassLoader()
                .getResourceAsStream("config/env.yaml");

        if (is == null) {
            throw new RuntimeException("env.yaml not found in resources/config");
        }

        config = yaml.load(is);
    }

    public static String getBaseUrl() {
        return config.get("baseUrl").toString();
    }

    public static int getTimeout() {
        return (int) config.getOrDefault("timeout", 5000);
    }

    public static String getEnvironment() {
        return config.get("env").toString();
    }
}
