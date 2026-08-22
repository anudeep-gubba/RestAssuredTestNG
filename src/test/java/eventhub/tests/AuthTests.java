package eventhub.tests;

// Covers POST /auth/register, POST /auth/login, and GET /auth/me — verified live against
// https://api.eventhub.rahulshettyacademy.com/api. A couple of real-API quirks worth knowing:
//   - A login with an email that was never registered returns 400 ("Invalid email or password"),
//     NOT 404 as the published API docs suggest — the API doesn't reveal whether the email exists.
//   - Every registration needs a brand-new email, so this test generates one at runtime instead
//     of hardcoding it (re-running with the same email would 400 as "already registered").

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class AuthTests extends BaseEventHubTest {

    @Test
    public void registerNewUser_returns201AndToken() {
        String newEmail = "restassured.notes+" + System.currentTimeMillis() + "@example.com";

        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body("{ \"email\": \"" + newEmail + "\", \"password\": \"secret123\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(201)
            .body("success", equalTo(true))
            .body("token", not(emptyOrNullString()))
            .body("user.email", equalTo(newEmail));
    }

    @Test
    public void registerDuplicateEmail_returns400() {
        // TEST_EMAIL is already a registered account, so registering it again must fail.
        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body("{ \"email\": \"" + TEST_EMAIL + "\", \"password\": \"" + TEST_PASSWORD + "\" }")
        .when()
            .post("/auth/register")
        .then()
            .statusCode(400)
            .body("success", equalTo(false))
            .body("error", equalTo("Email already registered"));
    }

    @Test
    public void login_validCredentials_returns200AndToken() {
        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body("{ \"email\": \"" + TEST_EMAIL + "\", \"password\": \"" + TEST_PASSWORD + "\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("token", not(emptyOrNullString()))
            .body("user.email", equalTo(TEST_EMAIL));
    }

    // ---------- Negative tests ----------

    @Test
    public void login_wrongPassword_returns400() {
        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body("{ \"email\": \"" + TEST_EMAIL + "\", \"password\": \"totallyWrongPassword\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(400)
            .body("success", equalTo(false));
    }

    @Test
    public void login_nonExistentUser_returns400NotFound() {
        // Real behavior differs from the published docs: this is 400, not 404 — the API
        // deliberately doesn't reveal whether an email is registered.
        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body("{ \"email\": \"no-such-user-" + System.currentTimeMillis() + "@example.com\", "
                + "\"password\": \"secret123\" }")
        .when()
            .post("/auth/login")
        .then()
            .statusCode(400)
            .body("success", equalTo(false));
    }

    @Test
    public void authMe_withValidToken_returnsUser() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/auth/me")
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("user.email", equalTo(TEST_EMAIL));
    }

    @Test
    public void authMe_withoutToken_returns401() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/auth/me")
        .then()
            .statusCode(401)
            .body("success", equalTo(false));
    }
}
