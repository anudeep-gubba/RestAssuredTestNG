package tests;

// Notes.md §41: PUT & DELETE on their own, matching the topic-by-topic structure of Part 4
// (§19/§20 already bundle these into the quick-start CRUD classes).

import io.restassured.http.ContentType;
import models.Post;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class PutDeleteTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    @Test
    public void putRequest() {
        Post updatedPost = new Post();
        updatedPost.setUserId(1);
        updatedPost.setTitle("Updated Title via PUT");
        updatedPost.setBody("Updated body content.");

        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body(updatedPost)
        .when()
            .put("/posts/1")
        .then()
            .statusCode(200)
            .body("title", equalTo("Updated Title via PUT"));
    }

    @Test
    public void deleteRequest() {
        given()
            .baseUri(BASE_URI)
        .when()
            .delete("/posts/1")
        .then()
            .statusCode(200); // jsonplaceholder returns 200 with an empty {} body
    }
}
