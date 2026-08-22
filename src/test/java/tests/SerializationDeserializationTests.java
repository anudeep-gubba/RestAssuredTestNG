package tests;

// Notes.md §37, §38, §39, §42: serialization (Java -> JSON), deserialization (JSON -> Java),
// deserializing a JSON array into List<T>, and the full POST -> serialize -> send ->
// deserialize round trip.

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import models.Post;
import models.User;
import org.testng.annotations.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

public class SerializationDeserializationTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- §37 Serialization (Object -> JSON) ----------
    @Test
    public void serializationDemo() {
        Post newPost = new Post();
        newPost.setUserId(10);
        newPost.setTitle("Learning Rest Assured");
        newPost.setBody("Serialization sends this whole object as the JSON request body.");

        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body(newPost)              // <-- Rest Assured serializes the POJO to JSON internally
        .when()
            .post("/posts")
        .then()
            .statusCode(201)
            .body("title", equalTo("Learning Rest Assured"))
            .body("userId", equalTo(10));
    }

    // ---------- §38 Deserialization (JSON -> Object) ----------
    @Test
    public void deserializationDemo() {
        Post post =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts/1")
            .then()
                .statusCode(200)
                .extract()
                .as(Post.class);         // <-- JSON response deserialized into a Post object

        System.out.println("Post title: " + post.getTitle());
        System.out.println("Post userId: " + post.getUserId());
    }

    @Test
    public void deserializeNestedObject() {
        User user =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/users/1")
            .then()
                .statusCode(200)
                .extract()
                .as(User.class);

        System.out.println("User city: " + user.getAddress().getCity());
        System.out.println("Company: " + user.getCompany().getName());
    }

    // ---------- §39 Deserializing JSON Arrays into List<T> ----------
    @Test
    public void deserializeJsonArrayToList() {
        Response response =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/posts?userId=1");

        List<Post> posts = response.jsonPath().getList("", Post.class);

        System.out.println("Number of posts: " + posts.size());
        System.out.println("First post title: " + posts.get(0).getTitle());
    }

    @Test
    public void deserializeUsersArray() {
        Response response =
            given()
                .baseUri(BASE_URI)
            .when()
                .get("/users");

        List<User> users = response.jsonPath().getList("", User.class);
        users.forEach(u -> System.out.println(u.getName() + " -> " + u.getAddress().getCity()));
    }

    // ---------- §42 Full Round Trip ----------
    @Test
    public void fullRoundTripSerializationDeserialization() {
        // 1. Build the object (this is what gets serialized)
        Post requestPost = new Post();
        requestPost.setUserId(99);
        requestPost.setTitle("Full round trip test");
        requestPost.setBody("Object -> JSON -> API -> JSON -> Object");

        // 2. Send it (serialization happens automatically) and deserialize the response
        Post responsePost =
            given()
                .baseUri(BASE_URI)
                .contentType(ContentType.JSON)
                .body(requestPost)
            .when()
                .post("/posts")
            .then()
                .statusCode(201)
                .extract()
                .as(Post.class);

        // 3. Work with the deserialized object directly
        System.out.println("New post id assigned by server: " + responsePost.getId());
        System.out.println("Echoed title: " + responsePost.getTitle());
    }
}
