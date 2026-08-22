package tests;

// Notes.md §36: Authentication (Basic, Preemptive, Bearer/OAuth2).
//
// jsonplaceholder.typicode.com has no auth-protected endpoints, so Basic/Preemptive auth stay
// as disabled syntax reference below — there's no real endpoint on any API used elsewhere in
// this project that needs them.
//
// The Bearer/OAuth2 test IS live: it logs into the EventHub practice API
// (https://api.eventhub.rahulshettyacademy.com) and reuses the token on a protected call.
// Verified endpoints (the ones originally guessed in Notes.md, /api/ems/auth/login and
// /api/ems/events, don't exist — corrected here to the real ones):
//   - POST /api/auth/login  -> { success, token, user }
//   - GET  /api/events      -> 401 without a token, 200 with "Authorization: Bearer <token>"

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class AuthenticationSyntaxReference {

    private static final String BASE_URI = "https://your-real-api.example.com";
    private static final String EVENTHUB_BASE_URI = "https://api.eventhub.rahulshettyacademy.com";

    // EventHub authenticates via email/password + a returned token, not HTTP Basic auth —
    // these two stay as generic syntax reference for an API that does support Basic auth.
    @Test(enabled = false)
    public void basicAuthentication() {
        given()
            .baseUri(BASE_URI)
            .auth()
            .basic("theUsername", "thePassword")
        .when()
            .get("/some-protected-endpoint")
        .then()
            .statusCode(200);
    }

    @Test(enabled = false)
    public void preemptiveBasicAuthentication() {
        // Sends credentials on the first request instead of waiting for a 401 challenge —
        // some servers require this.
        given()
            .baseUri(BASE_URI)
            .auth()
            .preemptive()
            .basic("theUsername", "thePassword")
        .when()
            .get("/some-protected-endpoint")
        .then()
            .statusCode(200);
    }

    // Live: log in once, reuse the returned token as a Bearer token on a protected call.
    @Test
    public void loginThenReuseTokenPattern() {
        String token =
            given()
                .baseUri(EVENTHUB_BASE_URI)
                .contentType(ContentType.JSON)
                .body("{ \"email\": \"apiTesting@gmail.com\", \"password\": \"secret123\" }")
            .when()
                .post("/api/auth/login")
            .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .extract()
                .path("token");

        given()
            .baseUri(EVENTHUB_BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/api/events")
        .then()
            .statusCode(200)
            .body("success", equalTo(true));
    }
}
