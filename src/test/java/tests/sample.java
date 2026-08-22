package tests;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import models.Post;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;

public class sample {
    private static final String BASE_URL = "https://jsonplaceholder.typicode.com";

    @Test
    public void create() {
        Post newPost = new Post();
        newPost.setUserId(10);
        newPost.setTitle("Learning Rest Assured CRUD");
        newPost.setBody("This post is created via a POST request.");
        Post created =
                given()
                        .baseUri(BASE_URL)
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
    }
