package apiframework.secrets;

import apiframework.config.ConfigManager;
import apiframework.exceptions.ApiFrameworkException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves sensitive values (credentials, API keys, tokens) without ever hardcoding
 * or committing them, and redacts them out of anything that might end up in a
 * report or log file.
 *
 * <p>Lookup order for a key, e.g. {@code "test.user.password"}:</p>
 * <ol>
 *   <li>Environment variable — {@code TEST_USER_PASSWORD}</li>
 *   <li>JVM system property — {@code test.user.password}</li>
 *   <li>A classpath properties file at {@code <secretsDir>/secrets.properties},
 *       optionally overridden per environment by {@code <secretsDir>/<env>.secrets.properties}</li>
 * </ol>
 *
 * <p>None of those files are meant to be committed — only the {@code *.properties.example}
 * templates that document the expected keys are. See the project's {@code .gitignore}.</p>
 */
public final class SecretStore {

    private static final Logger log = LoggerFactory.getLogger(SecretStore.class);

    /** JSON field names whose values get redacted by {@link #redact(String)}. */
    private static final Pattern SENSITIVE_JSON_FIELD = Pattern.compile(
            "(?i)(\"(?:password|token|secret|apikey|api_key|accesstoken|access_token|"
                    + "refreshtoken|refresh_token|clientsecret|client_secret)\"\\s*:\\s*)\"[^\"]*\"");

    /** Matches a bearer token wherever it appears outside JSON, e.g. in a header dump. */
    private static final Pattern BEARER_TOKEN = Pattern.compile("(?i)(Bearer\\s+)[A-Za-z0-9\\-_.]+");

    private final Properties fileSecrets;

    /** Defaults to the {@code secrets} folder on the classpath. */
    public SecretStore() {
        this("secrets");
    }

    public SecretStore(String secretsDir) {
        this.fileSecrets = loadFileSecrets(secretsDir);
    }

    /** Returns the secret, or throws if it isn't defined anywhere. The exception never includes the value. */
    public String getRequired(String key) {
        String value = getOptional(key, null);
        if (value == null) {
            throw new ApiFrameworkException("Missing required secret [" + key + "]. Set env var ["
                    + toEnvVarName(key) + "], system property [-D" + key + "=...], or add it to a secrets properties file.");
        }
        return value;
    }

    /** Returns the secret, or {@code defaultValue} if it isn't defined anywhere. */
    public String getOptional(String key, String defaultValue) {
        String fromEnv = System.getenv(toEnvVarName(key));
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        String fromSystemProperty = System.getProperty(key);
        if (fromSystemProperty != null && !fromSystemProperty.isBlank()) {
            return fromSystemProperty;
        }
        String fromFile = fileSecrets.getProperty(key);
        if (fromFile != null && !fromFile.isBlank()) {
            return fromFile;
        }
        return defaultValue;
    }

    /**
     * Redacts well-known sensitive fields (password, token, secret, API keys, ...) out of a
     * JSON string, plus any bearer token found in free text. Safe to call on any text —
     * returns it unchanged if nothing matches. Used by {@code ApiClient} so request/response
     * bodies attached to the Extent report and log files never carry live credentials.
     */
    public static String redact(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = replaceAll(SENSITIVE_JSON_FIELD, text, group1 -> group1 + "\"***REDACTED***\"");
        result = replaceAll(BEARER_TOKEN, result, group1 -> group1 + "***REDACTED***");
        return result;
    }

    private static String replaceAll(Pattern pattern, String input, java.util.function.UnaryOperator<String> replacement) {
        Matcher matcher = pattern.matcher(input);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(out, Matcher.quoteReplacement(replacement.apply(matcher.group(1))));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    private Properties loadFileSecrets(String secretsDir) {
        Properties merged = new Properties();
        loadIfPresent(secretsDir + "/secrets.properties", merged);
        String env = ConfigManager.getInstance().getEnvironment().name().toLowerCase();
        loadIfPresent(secretsDir + "/" + env + ".secrets.properties", merged);
        return merged;
    }

    private void loadIfPresent(String resource, Properties target) {
        try (InputStream in = SecretStore.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                return;
            }
            Properties loaded = new Properties();
            loaded.load(in);
            target.putAll(loaded);
            log.debug("Loaded secrets file [{}] ({} key(s) — values are never logged)", resource, loaded.size());
        } catch (IOException e) {
            throw new ApiFrameworkException("Failed to read secrets file: " + resource, e);
        }
    }

    private static String toEnvVarName(String key) {
        return key.toUpperCase().replaceAll("[^A-Z0-9]", "_");
    }
}
