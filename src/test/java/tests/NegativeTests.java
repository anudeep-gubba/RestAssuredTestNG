package tests;

// Notes.md §34: collection size/contents, negative assertions (still a happy-path request,
// asserting something is NOT true), and a real negative test (a deliberately-broken request
// that should fail the way it's supposed to).

import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class NegativeTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    @Test
    public void collectionSizeValidation() {
        // GET /posts?userId=1 -> exactly 10 posts belong to user 1
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts?userId=1")
        .then()
            .statusCode(200)
            .body("$", hasSize(10));
    }

    @Test
    public void collectionContentsValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts?userId=1")
        .then()
            .body("id", hasItems(1, 2, 3));
    }

    // Negative assertion — still a happy-path request, just asserting something is NOT true
    @Test
    public void negativeAssertion() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .body("title", not(equalTo("")))
            .body("userId", not(equalTo(999)));
    }

    // Negative test — deliberately triggering a failure scenario and asserting the API
    // fails the way it's supposed to
    @Test
    public void notFoundNegativeTest() {
        // post 99999 doesn't exist -> the API should 404, not silently return 200
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/99999")
        .then()
            .statusCode(404);
    }
}
