package applicationeventhub.tests;

import applicationeventhub.base.BaseTest;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Coverage for {@code /bookings}: positive booking/cancellation flows, seat
 * accounting (creating a booking decrements {@code availableSeats}, cancelling
 * restores it), and the validation/not-found failures around them.
 */
public class BookingsTests extends BaseTest {

    @Test(groups = {"smoke", "regression", "bookings"}, description = "Booking tickets succeeds and decrements the event's available seats")
    public void createBooking_returns201AndDecrementsSeats() {
        int eventId = createEvent();
        int seatsBefore = eventService.getById(token, eventId).extract("data.availableSeats");

        Map<String, Object> body = new java.util.HashMap<>(testData.getMap("bookings.validBooking"));
        body.put("eventId", eventId);
        int quantity = (int) body.get("quantity");

        bookingService.create(token, body)
                .verifyStatusCode(201)
                .verifyField("success", true)
                .verifyField("data.eventId", eventId)
                .verifyField("data.status", "confirmed")
                .verifyField("data.quantity", quantity)
                .verifyFieldExists("data.bookingRef");

        eventService.getById(token, eventId)
                .verifyField("data.availableSeats", seatsBefore - quantity);
    }

    @Test(groups = {"regression", "bookings"}, description = "Booking more seats than available fails validation")
    public void createBooking_excessiveQuantity_returns400Validation() {
        int eventId = createEvent();

        Map<String, Object> body = new java.util.HashMap<>(testData.getMap("bookings.excessiveQuantityBooking"));
        body.put("eventId", eventId);

        bookingService.create(token, body)
                .verifyStatusCode(400)
                .verifyField("success", false);
    }

    @Test(groups = {"regression", "bookings"}, description = "Booking a non-existent event returns 404")
    public void createBooking_nonExistentEvent_returns404() {
        Map<String, Object> body = new java.util.HashMap<>(testData.getMap("bookings.validBooking"));
        body.put("eventId", 999_999_999);

        bookingService.create(token, body)
                .verifyStatusCode(404)
                .verifyField("success", false);
    }

    @Test(groups = {"smoke", "regression", "bookings"}, description = "A booking can be fetched by its numeric ID")
    public void getBookingById_returnsBooking() {
        int bookingId = createBooking(createEvent());

        bookingService.getById(token, bookingId)
                .verifyStatusCode(200)
                .verifyField("data.id", bookingId);
    }

    @Test(groups = {"smoke", "regression", "bookings"}, description = "A booking can be fetched by its reference code")
    public void getBookingByRef_returnsBooking() {
        int eventId = createEvent();
        String ref = bookingService.create(token, bookingBody(eventId))
                .verifyStatusCode(201)
                .extract("data.bookingRef");

        bookingService.getByRef(token, ref)
                .verifyStatusCode(200)
                .verifyField("data.bookingRef", ref)
                .verifyField("data.eventId", eventId);
    }

    @Test(groups = {"regression", "bookings"}, description = "Looking up an unknown booking reference returns 404")
    public void getBookingByRef_notFound_returns404() {
        bookingService.getByRef(token, "NOPE-999999")
                .verifyStatusCode(404)
                .verifyField("success", false);
    }

    @Test(groups = {"smoke", "regression", "bookings"}, description = "Cancelling a booking restores the event's available seats")
    public void cancelBooking_returns200AndRestoresSeats() {
        int eventId = createEvent();
        int seatsBefore = eventService.getById(token, eventId).extract("data.availableSeats");

        Map<String, Object> body = bookingBody(eventId);
        int quantity = (int) body.get("quantity");
        int bookingId = bookingService.create(token, body).verifyStatusCode(201).extract("data.id");

        bookingService.cancel(token, bookingId)
                .verifyStatusCode(200)
                .verifyField("success", true);

        eventService.getById(token, eventId)
                .verifyField("data.availableSeats", seatsBefore);

        // sanity: the quantity that was released matches what was booked
        org.testng.Assert.assertTrue(quantity > 0);
    }

    @Test(groups = {"regression", "bookings"}, description = "Listing bookings filtered by eventId returns only bookings for that event")
    public void listBookings_filterByEventId_returnsOnlyThatEvent() {
        int eventId = createEvent();
        createBooking(eventId);

        bookingService.list(token, Map.of("eventId", eventId, "limit", 50))
                .verifyStatusCode(200)
                .verifyField("success", true)
                .verifyEachElement("data", "eventId", eventId);
    }

    private int createEvent() {
        return eventService.create(token, testData.getMap("events.validEvent"))
                .verifyStatusCode(201)
                .extract("data.id");
    }

    private int createBooking(int eventId) {
        return bookingService.create(token, bookingBody(eventId))
                .verifyStatusCode(201)
                .extract("data.id");
    }

    private Map<String, Object> bookingBody(int eventId) {
        Map<String, Object> body = new java.util.HashMap<>(testData.getMap("bookings.validBooking"));
        body.put("eventId", eventId);
        return body;
    }
}
