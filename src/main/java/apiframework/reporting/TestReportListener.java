package apiframework.reporting;

import apiframework.context.ScenarioContext;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.util.List;
import java.util.Map;

/**
 * Wires TestNG's test lifecycle to {@link ReportRecorder}. This is the only place
 * that starts/finishes a test record or flushes the report — testers write plain
 * {@code @Test} methods and get a full report (module grouping, every request/
 * response made, every assertion, failure details) for free.
 *
 * <p>{@code ApiClient} and {@code ApiResponse} log each request/response and each
 * assertion straight to the current test record as they happen, so the report reads
 * in the same order the test actually ran: call, then the checks made against it.
 * This listener only owns the record's start/end and the module a test belongs to.</p>
 *
 * <p>Self-registers via {@code META-INF/services/org.testng.ITestNGListener} — no
 * {@code testng.xml} or {@code @Listeners} annotation needed anywhere.</p>
 */
public class TestReportListener implements ITestListener, ISuiteListener {

    /** Domain tag -&gt; display name for module grouping. A tag not listed here falls back to a title-cased version of itself (see {@link #moduleFor}), so a new domain tag doesn't need a code change to show up correctly grouped — just less prettily named until added here. */
    private static final Map<String, String> MODULE_NAMES = Map.of(
            "auth", "Authentication",
            "bookings", "Bookings",
            "events", "Events",
            "health", "Health & Config",
            "e2e", "End-to-End"
    );

    @Override
    public void onTestStart(ITestResult result) {
        List<String> groups = List.of(result.getMethod().getGroups());
        String description = result.getMethod().getDescription();
        ReportRecorder.startTest(result.getMethod().getMethodName(),
                description == null ? "" : description, groups, moduleFor(groups));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ReportRecorder.finishTest(true, false, null);
        finishTest();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        Throwable t = result.getThrowable();
        ReportRecorder.finishTest(false, false, t == null ? "Test failed" : String.valueOf(t.getMessage()));
        finishTest();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        // A test can be skipped before onTestStart ever ran for it (e.g. a failed
        // @BeforeClass skips every @Test in the class without TestNG ever calling
        // onTestStart) — start a record now so it still shows up on the report.
        if (!ReportRecorder.hasActiveTest()) {
            List<String> groups = List.of(result.getMethod().getGroups());
            ReportRecorder.startTest(result.getMethod().getMethodName(), "", groups, moduleFor(groups));
        }
        Throwable t = result.getThrowable();
        ReportRecorder.finishTest(false, true, t == null ? "Skipped" : t.getMessage());
        finishTest();
    }

    private void finishTest() {
        ScenarioContext.remove();
    }

    @Override
    public void onFinish(ITestContext context) {
        // no-op: report is flushed once per suite in onFinish(ISuite), not per <test>
    }

    @Override
    public void onFinish(org.testng.ISuite suite) {
        ReportRecorder.flush();
    }

    private static String moduleFor(List<String> groups) {
        for (String group : groups) {
            String mapped = MODULE_NAMES.get(group);
            if (mapped != null) {
                return mapped;
            }
        }
        for (String group : groups) {
            if (!group.equals("smoke") && !group.equals("regression")) {
                return Character.toUpperCase(group.charAt(0)) + group.substring(1);
            }
        }
        return "Other";
    }
}
