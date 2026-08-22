package eventhub.tests;

// Covers GET/POST /events, GET/PUT/DELETE /events/{id} — verified live.
//
// Important, undocumented-by-the-spec behavior: every one of these needs a Bearer token.
// The published API docs only list a `security` requirement on GET /auth/me, but in practice
// the whole API sits behind a global auth check — every test here sends the token accordingly.
//
// Each test that creates an event cleans it up afterward (DELETE), since this hits a real,
// persistent backend — unlike jsonplaceholder, created data is NOT thrown away automatically.

import eventhub.models.CreateEventRequest;
import eventhub.models.Event;
import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class EventsTests extends BaseEventHubTest {

    private CreateEventRequest sampleEvent(String title) {
        CreateEventRequest event = new CreateEventRequest();
        event.setTitle(title);
        event.setDescription("Created by RestAssuredTestNG's eventhub test suite.");
        event.setCategory("Workshop");
        event.setVenue("Test Venue");
        event.setCity("Bangalore");
        event.setEventDate("2026-12-15T09:00:00.000Z");
        event.setPrice(100);
        event.setTotalSeats(50);
        return event;
    }

    @Test
    public void createEvent_returns201WithMatchingFields() {
        CreateEventRequest request = sampleEvent("RestAssured Create Test");

        long eventId =
            given()
                .baseUri(BASE_URI)
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(request)
            .when()
                .post("/events")
            .then()
                .statusCode(201)
                .body("success", equalTo(true))
                .body("data.title", equalTo("RestAssured Create Test"))
                .body("data.availableSeats", equalTo(50)) // starts equal to totalSeats
                .extract()
                .jsonPath().getLong("data.id");

        // cleanup
        given().baseUri(BASE_URI).auth().oauth2(token)
            .when().delete("/events/" + eventId)
            .then().statusCode(200);
    }

    @Test
    public void getEventById_returnsEvent() {
        long eventId = createEventForThisTest("RestAssured Get Test");
        try {
            Event event =
                given()
                    .baseUri(BASE_URI)
                    .auth().oauth2(token)
                .when()
                    .get("/events/" + eventId)
                .then()
                    .statusCode(200)
                    .extract()
                    .jsonPath().getObject("data", Event.class);

            org.testng.Assert.assertEquals(event.getTitle(), "RestAssured Get Test");
        } finally {
            deleteEvent(eventId);
        }
    }

    @Test
    public void updateEvent_returns200WithUpdatedFields() {
        long eventId = createEventForThisTest("RestAssured Update Test — Before");
        try {
            CreateEventRequest update = sampleEvent("RestAssured Update Test — After");
            update.setPrice(250);

            given()
                .baseUri(BASE_URI)
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(update)
            .when()
                .put("/events/" + eventId)
            .then()
                .statusCode(200)
                .body("success", equalTo(true))
                .body("data.title", equalTo("RestAssured Update Test — After"))
                .body("data.price", equalTo("250")); // API returns price as a string
        } finally {
            deleteEvent(eventId);
        }
    }

    @Test
    public void deleteEvent_thenGetReturns404() {
        long eventId = createEventForThisTest("RestAssured Delete Test");

        given().baseUri(BASE_URI).auth().oauth2(token)
            .when().delete("/events/" + eventId)
            .then().statusCode(200).body("success", equalTo(true));

        given().baseUri(BASE_URI).auth().oauth2(token)
            .when().get("/events/" + eventId)
            .then().statusCode(404).body("success", equalTo(false));
    }

    @Test
    public void listEvents_withCategoryFilter_returnsOnlyMatchingCategory() {
        // Filters against the platform's permanent seed events, so no fixture needed here.
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .queryParam("category", "Conference")
        .when()
            .get("/events")
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("data.category", everyItem(equalTo("Conference")));
    }

    // ---------- Negative tests ----------

    @Test
    public void getEventById_notFound_returns404() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/events/999999999")
        .then()
            .statusCode(404)
            .body("success", equalTo(false));
    }

    @Test
    public void createEvent_missingRequiredFields_returns400Validation() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .contentType(ContentType.JSON)
            .body("{ \"description\": \"missing everything else\" }")
        .when()
            .post("/events")
        .then()
            .statusCode(400)
            .body("success", equalTo(false))
            .body("error", equalTo("Validation failed"))
            .body("details.field", hasItem("title"));
    }

    @Test
    public void getEvents_withoutToken_returns401() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/events")
        .then()
            .statusCode(401)
            .body("success", equalTo(false));
    }

    // ---------- helpers ----------

    private long createEventForThisTest(String title) {
        return given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .contentType(ContentType.JSON)
            .body(sampleEvent(title))
        .when()
            .post("/events")
        .then()
            .statusCode(201)
            .extract()
            .jsonPath().getLong("data.id");
    }

    private void deleteEvent(long eventId) {
        given().baseUri(BASE_URI).auth().oauth2(token)
            .when().delete("/events/" + eventId)
            .then().statusCode(200);
    }
}
