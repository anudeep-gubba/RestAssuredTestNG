package tests;

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class CrudTestsBeginner {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- CREATE (POST) ----------
    @Test
    public void createPost() {
        String requestBody =
                "{ \"userId\": 10, \"title\": \"Learning Rest Assured CRUD\", " +
                        "\"body\": \"This post is created via a POST request.\" }";

        given()
                .baseUri(BASE_URI)
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .post("/posts")
                .then()
                .statusCode(201)
                .body("title", equalTo("Learning Rest Assured CRUD"))
                .body("userId", equalTo(10));
    }

    // ---------- READ (GET) ----------
    @Test
    public void readPost() {
        given()
                .baseUri(BASE_URI)
                .when()
                .get("/posts/1")
                .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("userId", equalTo(1))
                .body("title", not(emptyString()));
    }

    // ---------- UPDATE (PUT) ----------
    @Test
    public void updatePost() {
        String requestBody =
                "{ \"userId\": 1, \"title\": \"Updated Title via PUT\", " +
                        "\"body\": \"Updated body content.\" }";

        given()
                .baseUri(BASE_URI)
                .contentType(ContentType.JSON)
                .body(requestBody)
                .when()
                .put("/posts/1")
                .then()
                .statusCode(200)
                .body("title", equalTo("Updated Title via PUT"));
    }

    // ---------- DELETE ----------
    @Test
    public void deletePost() {
        given()
                .baseUri(BASE_URI)
                .when()
                .delete("/posts/1")
                .then()
                .statusCode(200); // jsonplaceholder returns 200 with an empty {} body
    }
}