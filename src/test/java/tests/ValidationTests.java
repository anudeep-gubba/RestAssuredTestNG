package tests;

// Notes.md §23–§26, §29: status code/line, headers, Hamcrest matchers, body validation,
// and combining multiple assertions on one request — all against jsonplaceholder.

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class ValidationTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- §23 Status Code & Status Line ----------
    @Test
    public void statusCodeValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .statusCode(200);
    }

    @Test
    public void statusLineValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .statusLine(containsString("200"));
    }

    // ---------- §24 Response Header Validation ----------
    @Test
    public void headerValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .header("Content-Type", containsString("application/json"));
    }

    @Test
    public void multipleHeaderValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .statusCode(200)
            .header("Content-Type", containsString("application/json"))
            .header("Cache-Control", containsString("max-age"));
    }

    // ---------- §25 Hamcrest Matchers ----------
    @Test
    public void hamcrestMatchersDemo() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .body("userId", equalTo(1))                     // equalTo()
            .body("title", not(emptyString()))               // not()
            .body("id", greaterThan(0))                       // greaterThan()
            .body("id", lessThan(101));                        // lessThan()

        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts")
        .then()
            .body("userId", hasItem(1))                        // hasItem()
            .body("userId", hasItems(1, 2, 3));                 // hasItems()
    }

    // ---------- §26 Response Body Validation ----------
    @Test
    public void bodyValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .body("userId", equalTo(1))
            .body("id", equalTo(1))
            .body("title", not(emptyString()));
    }

    // ---------- §29 Combining Multiple Assertions ----------
    @Test
    public void combinedAssertions() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .body("userId", equalTo(1))
            .body("id", equalTo(1))
            .body("title", not(emptyString()));
    }

    // ---------- §35 Complete Validation Example ----------
    @Test
    public void completeValidationExample() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/users/1")
        .then()
            .statusCode(200)
            .contentType(ContentType.JSON)
            .header("Content-Type", containsString("application/json"))
            .body("id", equalTo(1))
            .body("name", equalTo("Leanne Graham"))
            .body("email", containsString("@"))
            .body("address.city", not(emptyString()));
    }
}
