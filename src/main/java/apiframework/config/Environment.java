package apiframework.config;

/**
 * Supported execution environments. The active environment is selected via the
 * {@code env} system property (e.g. {@code -Denv=qa}) and defaults to {@link #QA}.
 */
public enum Environment {
    QA,
    STAGING,
    PROD;

    /**
     * Resolves an environment name (case-insensitive) to an {@link Environment}.
     * Falls back to {@link #QA} when the value is null/blank/unrecognized.
     */
    public static Environment fromString(String value) {
        if (value == null || value.isBlank()) {
            return QA;
        }
        try {
            return Environment.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return QA;
        }
    }

    public String propertiesFileName() {
        return name().toLowerCase() + ".properties";
    }
}
