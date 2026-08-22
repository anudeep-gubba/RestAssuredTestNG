package eventhub.tests;

// Covers GET/POST /bookings, GET /bookings/ref/{ref}, GET/DELETE /bookings/{id} — verified live.
//
// Bookings need an event to book against, so every test creates its own throwaway event first
// (via the Events endpoints from EventsTests) and deletes it afterward — deleting an event
// cascades and removes its bookings too, so that alone is enough cleanup.
//
// One documented behavior worth calling out: creating a booking decrements the event's
// availableSeats, and cancelling (DELETE) a booking restores them — both verified below.
// Also: bookingRef is actually formatted "R-XXXXXX" in practice, not "EVT-XXXXXX" as the
// docs' example suggests.

import eventhub.models.Booking;
import eventhub.models.CreateBookingRequest;
import eventhub.models.CreateEventRequest;
import io.restassured.http.ContentType;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class BookingsTests extends BaseEventHubTest {

    private long fixtureEventId;
    private static final int FIXTURE_TOTAL_SEATS = 20;

    @BeforeMethod
    public void createFixtureEvent() {
        CreateEventRequest event = new CreateEventRequest();
        event.setTitle("RestAssured Booking Fixture");
        event.setDescription("Throwaway event created to book tickets against.");
        event.setCategory("Workshop");
        event.setVenue("Test Venue");
        event.setCity("Bangalore");
        event.setEventDate("2026-12-15T09:00:00.000Z");
        event.setPrice(50);
        event.setTotalSeats(FIXTURE_TOTAL_SEATS);

        fixtureEventId =
            given()
                .baseUri(BASE_URI)
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(event)
            .when()
                .post("/events")
            .then()
                .statusCode(201)
                .extract()
                .jsonPath().getLong("data.id");
    }

    @AfterMethod
    public void deleteFixtureEvent() {
        // Cascades: deleting the event also deletes any bookings made against it.
        given().baseUri(BASE_URI).auth().oauth2(token)
            .when().delete("/events/" + fixtureEventId)
            .then().statusCode(200);
    }

    private CreateBookingRequest bookingFor(long eventId, int quantity) {
        CreateBookingRequest booking = new CreateBookingRequest();
        booking.setEventId(eventId);
        booking.setCustomerName("Test Customer");
        booking.setCustomerEmail("test.customer@example.com");
        booking.setCustomerPhone("+91-9876543210");
        booking.setQuantity(quantity);
        return booking;
    }

    @Test
    public void createBooking_returns201AndDecrementsSeats() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .contentType(ContentType.JSON)
            .body(bookingFor(fixtureEventId, 3))
        .when()
            .post("/bookings")
        .then()
            .statusCode(201)
            .body("success", equalTo(true))
            .body("data.status", equalTo("confirmed"))
            .body("data.quantity", equalTo(3))
            .body("data.bookingRef", startsWith("R-"));

        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/events/" + fixtureEventId)
        .then()
            .statusCode(200)
            .body("data.availableSeats", equalTo(FIXTURE_TOTAL_SEATS - 3));
    }

    @Test
    public void getBookingById_returnsBooking() {
        long bookingId = createBooking(2);

        Booking booking =
            given()
                .baseUri(BASE_URI)
                .auth().oauth2(token)
            .when()
                .get("/bookings/" + bookingId)
            .then()
                .statusCode(200)
                .extract()
                .jsonPath().getObject("data", Booking.class);

        org.testng.Assert.assertEquals(booking.getEventId(), fixtureEventId);
        org.testng.Assert.assertEquals(booking.getQuantity(), 2);
    }

    @Test
    public void getBookingByRef_returnsBooking() {
        String ref =
            given()
                .baseUri(BASE_URI)
                .auth().oauth2(token)
                .contentType(ContentType.JSON)
                .body(bookingFor(fixtureEventId, 1))
            .when()
                .post("/bookings")
            .then()
                .statusCode(201)
                .extract()
                .path("data.bookingRef");

        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/bookings/ref/" + ref)
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("data.bookingRef", equalTo(ref));
    }

    @Test
    public void listBookings_filterByEventId_returnsOnlyThatEvent() {
        createBooking(1);

        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .queryParam("eventId", fixtureEventId)
        .when()
            .get("/bookings")
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("data.eventId", everyItem(equalTo((int) fixtureEventId)));
    }

    @Test
    public void cancelBooking_returns200AndRestoresSeats() {
        long bookingId = createBooking(4);

        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .delete("/bookings/" + bookingId)
        .then()
            .statusCode(200)
            .body("success", equalTo(true))
            .body("message", equalTo("Booking cancelled"));

        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/events/" + fixtureEventId)
        .then()
            .statusCode(200)
            .body("data.availableSeats", equalTo(FIXTURE_TOTAL_SEATS)); // fully restored
    }

    // ---------- Negative tests ----------

    @Test
    public void createBooking_excessiveQuantity_returns400Validation() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .contentType(ContentType.JSON)
            .body(bookingFor(fixtureEventId, 99)) // max allowed is 10
        .when()
            .post("/bookings")
        .then()
            .statusCode(400)
            .body("success", equalTo(false))
            .body("details.field", hasItem("quantity"));
    }

    @Test
    public void createBooking_nonExistentEvent_returns404() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .contentType(ContentType.JSON)
            .body(bookingFor(999999999L, 1))
        .when()
            .post("/bookings")
        .then()
            .statusCode(404)
            .body("success", equalTo(false));
    }

    @Test
    public void getBookingByRef_notFound_returns404() {
        given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
        .when()
            .get("/bookings/ref/R-DOESNOTEXIST")
        .then()
            .statusCode(404)
            .body("success", equalTo(false));
    }

    // ---------- helper ----------

    private long createBooking(int quantity) {
        return given()
            .baseUri(BASE_URI)
            .auth().oauth2(token)
            .contentType(ContentType.JSON)
            .body(bookingFor(fixtureEventId, quantity))
        .when()
            .post("/bookings")
        .then()
            .statusCode(201)
            .extract()
            .jsonPath().getLong("data.id");
    }
}
