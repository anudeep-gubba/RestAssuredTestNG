package apiframework.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import apiframework.exceptions.ApiFrameworkException;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads centralized JSON test data from a classpath folder and hands it to
 * tests as ready-to-use request bodies. Knows nothing about any particular
 * project — the folder is passed in by the caller, e.g.
 * {@code new TestDataManager("applicationeventhub/testdata")}.
 *
 * <p>Lookup uses a dotted path where the first segment is the file name, e.g.
 * {@code get("events.validEvent")} reads {@code <baseDir>/events.json} -> {@code validEvent}.
 * String leaves may contain {@code ${PLACEHOLDER}} tokens (random email, phone,
 * future date, etc.) which are resolved fresh on every call — a tester adds or
 * edits a dataset by editing JSON only, never framework code.</p>
 */
public final class TestDataManager {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Z_]+)(?::([^}]*))?}");
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String baseDir;
    private final Map<String, JsonNode> fileCache = new ConcurrentHashMap<>();

    /** Defaults to the {@code testdata} folder on the classpath. */
    public TestDataManager() {
        this("testdata");
    }

    public TestDataManager(String baseDir) {
        this.baseDir = baseDir;
    }

    /** Returns the value at {@code dotPath} as a request-body-ready Map, with placeholders resolved. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getMap(String dotPath) {
        JsonNode node = resolveNode(dotPath);
        Object converted = MAPPER.convertValue(node, Object.class);
        Object resolved = resolvePlaceholders(converted);
        if (!(resolved instanceof Map)) {
            throw new ApiFrameworkException("Test data at [" + dotPath + "] is not a JSON object");
        }
        return (Map<String, Object>) resolved;
    }

    /** Returns the value at {@code dotPath} as a resolved string. */
    public String getString(String dotPath) {
        JsonNode node = resolveNode(dotPath);
        return resolveString(node.asText());
    }

    private JsonNode resolveNode(String dotPath) {
        String[] parts = dotPath.split("\\.", 2);
        if (parts.length == 0) {
            throw new ApiFrameworkException("Invalid test data path: " + dotPath);
        }
        JsonNode root = loadFile(parts[0]);
        if (parts.length == 1) {
            return root;
        }
        JsonNode current = root;
        for (String segment : parts[1].split("\\.")) {
            current = current.path(segment);
        }
        if (current.isMissingNode()) {
            throw new ApiFrameworkException("Test data path not found: " + dotPath);
        }
        return current;
    }

    private JsonNode loadFile(String fileName) {
        return fileCache.computeIfAbsent(fileName, name -> {
            String resource = baseDir + "/" + name + ".json";
            try (InputStream in = TestDataManager.class.getClassLoader().getResourceAsStream(resource)) {
                if (in == null) {
                    throw new ApiFrameworkException("Test data file not found on classpath: " + resource);
                }
                return MAPPER.readTree(in);
            } catch (IOException e) {
                throw new ApiFrameworkException("Failed to read test data file: " + resource, e);
            }
        });
    }

    @SuppressWarnings("unchecked")
    private Object resolvePlaceholders(Object value) {
        if (value instanceof String s) {
            return resolveString(s);
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> resolved = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                resolved.put((String) entry.getKey(), resolvePlaceholders(entry.getValue()));
            }
            return resolved;
        }
        if (value instanceof java.util.List<?> list) {
            return list.stream().map(this::resolvePlaceholders).toList();
        }
        return value;
    }

    private String resolveString(String input) {
        Matcher matcher = PLACEHOLDER.matcher(input);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String token = matcher.group(1);
            String arg = matcher.group(2);
            matcher.appendReplacement(result, Matcher.quoteReplacement(resolveToken(token, arg)));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private String resolveToken(String token, String arg) {
        return switch (token) {
            case "RANDOM_EMAIL" -> DataGenerator.randomEmail();
            case "RANDOM_STRING" -> DataGenerator.randomAlphanumeric(arg == null ? 8 : Integer.parseInt(arg));
            case "RANDOM_PHONE" -> DataGenerator.randomPhone();
            case "RANDOM_TITLE" -> DataGenerator.randomTitle();
            case "FUTURE_DATE" -> DataGenerator.futureDate(arg == null ? 30 : Integer.parseInt(arg));
            case "RANDOM_INT" -> resolveRandomInt(arg);
            default -> throw new ApiFrameworkException("Unknown test data placeholder: ${" + token + "}");
        };
    }

    private String resolveRandomInt(String arg) {
        if (arg == null || !arg.contains("-")) {
            throw new ApiFrameworkException("${RANDOM_INT:min-max} requires a min-max argument");
        }
        String[] bounds = arg.split("-", 2);
        return String.valueOf(DataGenerator.randomInt(Integer.parseInt(bounds[0]), Integer.parseInt(bounds[1])));
    }
}
