package apiframework.reporting;

import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import apiframework.context.ScenarioContext;
import org.testng.ISuiteListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

/**
 * Wires TestNG's test lifecycle to ExtentReports automatically. This is the only
 * place that calls createTest()/log()/pass()/fail()/flush() in the whole
 * framework — testers write plain {@code @Test} methods and get a full report
 * (test info, every request/response made, failure details) for free.
 *
 * <p>Registered once via {@code testng.xml} &lt;listeners&gt;.</p>
 */
public class ExtentTestListener implements ITestListener, ISuiteListener {

    @Override
    public void onTestStart(ITestResult result) {
        ReportContext.clear();
        String name = result.getMethod().getMethodName();
        String description = result.getMethod().getDescription();
        ExtentTest test = ExtentManager.startTest(name, description == null ? "" : description);
        for (String group : result.getMethod().getGroups()) {
            test.assignCategory(group);
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        attachApiCalls();
        ExtentManager.getTest().log(Status.PASS, "Test passed in "
                + (result.getEndMillis() - result.getStartMillis()) + " ms");
        finishTest();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        attachApiCalls();
        ExtentManager.getTest().log(Status.FAIL, result.getThrowable());
        finishTest();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest test = ExtentManager.getTest();
        if (test == null) {
            test = ExtentManager.startTest(result.getMethod().getMethodName(), "");
        }
        String reason = result.getThrowable() != null ? result.getThrowable().getMessage() : "Skipped";
        test.log(Status.SKIP, reason);
        finishTest();
    }

    private void attachApiCalls() {
        ExtentTest test = ExtentManager.getTest();
        for (String call : ReportContext.getCalls()) {
            test.info(call);
        }
    }

    private void finishTest() {
        ReportContext.remove();
        ScenarioContext.remove();
        ExtentManager.endTest();
    }

    @Override
    public void onFinish(ITestContext context) {
        // no-op: report is flushed once per suite in onFinish(ISuite), not per <test>
    }

    @Override
    public void onFinish(org.testng.ISuite suite) {
        ExtentManager.flush();
    }
}
