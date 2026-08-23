package apiframework.reporting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thread-safe buffer that {@code ApiClient} writes request/response summaries into,
 * and that {@code ExtentTestListener} drains onto the report at the end of each test.
 *
 * <p>This is what makes reporting automatic: a tester never calls a log/pass/fail
 * method — every API call a service makes is captured here without their involvement.</p>
 */
public final class ReportContext {

    private static final ThreadLocal<List<String>> CALL_LOG = ThreadLocal.withInitial(ArrayList::new);

    private ReportContext() {
    }

    public static void logCall(String summary) {
        CALL_LOG.get().add(summary);
    }

    /** Returns an immutable snapshot of the calls made so far on this thread. */
    public static List<String> getCalls() {
        return Collections.unmodifiableList(new ArrayList<>(CALL_LOG.get()));
    }

    /** Clears the buffer — called at the start of each test so logs don't leak across tests. */
    public static void clear() {
        CALL_LOG.get().clear();
    }

    public static void remove() {
        CALL_LOG.remove();
    }
}
