package eventhub.tests;

import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;

import static io.restassured.RestAssured.given;

// Shared setup for every EventHub test class: the base URI, the shared practice account,
// and a token obtained once per class (not once per test — logging in is itself covered by
// AuthTests, so other classes just need a valid token to call protected endpoints with).
public abstract class BaseEventHubTest {

    protected static final String BASE_URI = "https://api.eventhub.rahulshettyacademy.com/api";
    protected static final String TEST_EMAIL = "apiTesting@gmail.com";
    protected static final String TEST_PASSWORD = "secret123";

    protected String token;

    @BeforeClass
    public void loginOnceForThisClass() {
        token =
            given()
                .baseUri(BASE_URI)
                .contentType(ContentType.JSON)
                .body("{ \"email\": \"" + TEST_EMAIL + "\", \"password\": \"" + TEST_PASSWORD + "\" }")
            .when()
                .post("/auth/login")
            .then()
                .statusCode(200)
                .extract()
                .path("token");
    }
}
