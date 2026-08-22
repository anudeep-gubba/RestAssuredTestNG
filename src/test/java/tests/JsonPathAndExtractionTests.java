package tests;

// Notes.md §27, §28, §30, §31, §32, §33, §40: nested/array JSONPath, extracting values,
// validation vs extraction, headers, response time/content-type, and Groovy-style filtering.

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.testng.Assert.assertEquals;

public class JsonPathAndExtractionTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- §27 JSONPath — Nested Objects & Arrays ----------
    @Test
    public void nestedJsonPathValidation() {
        // GET /users/2 -> address.city = "Wisokyburgh"
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/users/2")
        .then()
            .statusCode(200)
            .body("address.city", equalTo("Wisokyburgh"))
            .body("company.name", not(emptyString()));
    }

    @Test
    public void jsonArrayIndexValidation() {
        // GET /posts -> array of 100 posts
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts")
        .then()
            .statusCode(200)
            .body("[0].userId", equalTo(1))
            .body("[1].id", equalTo(2));
    }

    // ---------- §28 Extracting Data from Arrays ----------
    @Test
    public void extractListOfValues() {
        Response response =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts");

        List<String> titles = response.jsonPath().getList("title", String.class);
        System.out.println("Total titles: " + titles.size());
        System.out.println("First title: " + titles.get(0));
    }

    // ---------- §30 Validation vs Extraction ----------
    @Test
    public void validationVsExtraction() {
        // VALIDATION — "is the id 1?"
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .body("id", equalTo(1));

        // EXTRACTION — "what is the id?"
        int id =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts/1")
            .then()
                .extract()
                .path("id");

        assertEquals(id, 1);
        System.out.println("Extracted id = " + id);
    }

    // ---------- §31 Extracting Headers & Cookies ----------
    @Test
    public void extractHeader() {
        String contentType =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts/1")
            .then()
                .extract()
                .header("Content-Type");

        System.out.println("Content-Type header = " + contentType);
    }

    // ---------- §32 Response Time & Content-Type Validation ----------
    @Test
    public void responseTimeValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .time(lessThan(3000L)); // milliseconds — keep thresholds generous
    }

    @Test
    public void contentTypeValidation() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .contentType(ContentType.JSON);
    }

    // ---------- §33 Response as String & Pretty Print ----------
    @Test
    public void responseAsStringAndPrettyPrint() {
        Response response =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts/1");

        String body = response.getBody().asString();
        System.out.println("Raw body: " + body);

        response.prettyPrint(); // formatted JSON to console — great for debugging
    }

    // ---------- §40 Advanced JSONPath — Filtering ----------
    @Test
    public void jsonPathFiltering() {
        Response response =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts");

        // Filter: only posts belonging to userId 1
        List<Map<String, ?>> userOnePosts =
            response.jsonPath().getList("findAll { it.userId == 1 }");

        System.out.println("Posts for user 1: " + userOnePosts.size());

        // Filter: titles longer than 40 characters
        List<String> longTitles =
            response.jsonPath().getList("findAll { it.title.length() > 40 }.title");

        System.out.println("Long titles found: " + longTitles.size());
    }
}
