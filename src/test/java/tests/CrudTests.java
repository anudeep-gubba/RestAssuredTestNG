package tests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import models.Post;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.testng.Assert.assertEquals;

public class CrudTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- CREATE (POST) ----------
    @Test
    public void createPost() {
        Post newPost = new Post();
        newPost.setUserId(10);
        newPost.setTitle("Learning Rest Assured CRUD");
        newPost.setBody("This post is created via a POST request.");

        Post created =
                given()
                        .baseUri(BASE_URI)
                        .contentType(ContentType.JSON)
                        .body(newPost)
                        .when()
                        .post("/posts")
                        .then()
                        .statusCode(201)
                        .body("title", equalTo(newPost.getTitle()))
                        .extract()
                        .as(Post.class);

        assertEquals(created.getTitle(), newPost.getTitle());
        System.out.println("Created post id: " + created.getId());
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