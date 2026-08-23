package eventhub.context;

import java.util.HashMap;
import java.util.Map;

/**
 * Thread-safe scratch space for passing values between chained API calls within
 * a test (e.g. an event ID created in step 1, used to book tickets in step 2).
 * Backed by a {@link ThreadLocal} map — never a shared static — so parallel test
 * methods/classes never see each other's data.
 */
public final class ScenarioContext {

    private static final ThreadLocal<Map<String, Object>> STORE = ThreadLocal.withInitial(HashMap::new);

    private ScenarioContext() {
    }

    public static void set(String key, Object value) {
        STORE.get().put(key, value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(String key) {
        return (T) STORE.get().get(key);
    }

    public static boolean contains(String key) {
        return STORE.get().containsKey(key);
    }

    /** Clears all values stored for the current thread — call between independent tests/scenarios. */
    public static void clear() {
        STORE.get().clear();
    }

    public static void remove() {
        STORE.remove();
    }
}
