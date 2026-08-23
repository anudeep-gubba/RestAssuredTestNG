package applicationeventhub.tests;

import applicationeventhub.base.BaseTest;
import org.testng.annotations.Test;

/**
 * Public, unauthenticated endpoints that report platform status.
 */
public class HealthAndConfigTests extends BaseTest {

    @Test(groups = {"smoke", "health"}, description = "GET /health reports the API and DB as up")
    public void healthCheck_returnsOkStatus() {
        healthService.health()
                .verifyStatusCode(200)
                .verifyField("status", "ok")
                .verifyField("dbStatus", "connected")
                .verifyFieldExists("timestamp");
    }

    @Test(groups = {"smoke", "health"}, description = "GET /config exposes public feature flags")
    public void getConfig_returnsFeatureFlags() {
        healthService.config()
                .verifyStatusCode(200)
                .verifyFieldExists("showExploreLinks");
    }
}
