package eventhub.reporting;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import eventhub.config.ConfigManager;

import java.io.File;

/**
 * Owns the single {@link ExtentReports} instance for the run and the thread-local
 * "current test" node. Nothing outside {@code eventhub.reporting} touches
 * ExtentReports directly — testers never call createTest()/log()/flush() themselves;
 * {@link ExtentTestListener} drives this class automatically from TestNG events.
 *
 * <p>The report is written to {@code index.html} at the project root so it can be
 * opened directly or published as a static page, matching the existing report
 * reference in this repository.</p>
 */
public final class ExtentManager {

    private static final ExtentReports EXTENT = create();
    private static final ThreadLocal<ExtentTest> CURRENT_TEST = new ThreadLocal<>();

    private ExtentManager() {
    }

    private static ExtentReports create() {
        String reportPath = new File(System.getProperty("user.dir"), "index.html").getAbsolutePath();

        ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
        spark.config().setTheme(Theme.STANDARD);
        spark.config().setDocumentTitle("EventHub API Automation Report");
        spark.config().setReportName("EventHub API Automation Framework");

        ExtentReports extent = new ExtentReports();
        extent.attachReporter(spark);

        ConfigManager config = ConfigManager.getInstance();
        extent.setSystemInfo("Environment", config.getEnvironment().name());
        extent.setSystemInfo("Base URL", config.getBaseUrl());
        extent.setSystemInfo("Java Version", System.getProperty("java.version"));
        extent.setSystemInfo("OS", System.getProperty("os.name"));
        return extent;
    }

    public static ExtentTest startTest(String name, String description) {
        ExtentTest test = EXTENT.createTest(name, description);
        CURRENT_TEST.set(test);
        return test;
    }

    public static ExtentTest getTest() {
        return CURRENT_TEST.get();
    }

    public static void endTest() {
        CURRENT_TEST.remove();
    }

    public static void flush() {
        EXTENT.flush();
    }
}
