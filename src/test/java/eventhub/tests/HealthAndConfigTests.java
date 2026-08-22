package eventhub.tests;

// Covers GET /health and GET /config — the only two public endpoints, no token needed.
// Not extending BaseEventHubTest since these don't require logging in at all.

import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class HealthAndConfigTests {

    private static final String BASE_URI = "https://api.eventhub.rahulshettyacademy.com/api";

    @Test
    public void healthCheck_returnsOkStatus() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/health")
        .then()
            .statusCode(200)
            .body("status", equalTo("ok"))
            .body("dbStatus", equalTo("connected"));
    }

    @Test
    public void getConfig_returnsFeatureFlags() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/config")
        .then()
            .statusCode(200)
            .body("showExploreLinks", notNullValue());
    }
}
