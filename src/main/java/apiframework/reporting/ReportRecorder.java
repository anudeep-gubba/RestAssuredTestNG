package apiframework.reporting;

import apiframework.config.ConfigManager;
import apiframework.reporting.ReportModel.ApiCallEvent;
import apiframework.reporting.ReportModel.AssertionEvent;
import apiframework.reporting.ReportModel.Outcome;
import apiframework.reporting.ReportModel.TestRecord;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Collects one {@link TestRecord} per test method (thread-local — TestNG runs a given
 * test method start-to-finish on a single thread, even under {@code parallel="classes"})
 * and accumulates every finished record into one suite-wide list that {@link #flush()}
 * hands to {@link HtmlReportRenderer} to write once, at suite end.
 *
 * <p>This is the only class {@code ApiClient}, {@code ApiResponse} and {@code
 * TestReportListener} talk to for reporting — none of them (or anything outside this
 * package) knows {@link ReportModel} or HTML rendering exist.</p>
 */
public final class ReportRecorder {

    private static final long SUITE_START_MILLIS = System.currentTimeMillis();
    private static final List<TestRecord> COMPLETED = new CopyOnWriteArrayList<>();
    private static final ThreadLocal<TestRecord> CURRENT = new ThreadLocal<>();

    private ReportRecorder() {
    }

    public static void startTest(String name, String description, List<String> groups, String module) {
        CURRENT.set(new TestRecord(name, description, groups, module, System.currentTimeMillis()));
    }

    /** {@code true} once {@link #startTest} has run for the calling thread and before its matching {@link #finishTest}. */
    public static boolean hasActiveTest() {
        return CURRENT.get() != null;
    }

    public static void logApiCall(String method, String endpoint, String url, int statusCode, long durationMs,
                                   String requestHeaders, String requestBody, String responseBody) {
        TestRecord test = CURRENT.get();
        if (test != null) {
            test.events.add(new ApiCallEvent(method, endpoint, url, statusCode, durationMs,
                    requestHeaders, requestBody, responseBody));
        }
    }

    public static void logAssertion(String label, boolean passed, String expected, String actual, String detail) {
        TestRecord test = CURRENT.get();
        if (test != null) {
            test.events.add(new AssertionEvent(label, passed, expected, actual, detail));
        }
    }

    public static void finishTest(boolean passed, boolean skipped, String errorMessage) {
        TestRecord test = CURRENT.get();
        if (test == null) {
            return;
        }
        test.endMillis = System.currentTimeMillis();
        test.outcome = skipped ? Outcome.SKIP : (passed ? Outcome.PASS : Outcome.FAIL);
        test.errorMessage = errorMessage;
        COMPLETED.add(test);
        CURRENT.remove();
    }

    /** Writes the whole suite's collected results to disk as one HTML report. Safe to call more than once — each call re-renders the current snapshot. */
    public static void flush() {
        HtmlReportRenderer.render(ConfigManager.getInstance(), SUITE_START_MILLIS, System.currentTimeMillis(), List.copyOf(COMPLETED));
    }
}
