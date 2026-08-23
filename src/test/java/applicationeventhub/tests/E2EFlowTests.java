package applicationeventhub.tests;

import apiframework.context.ScenarioContext;
import applicationeventhub.base.BaseTest;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * End-to-end flows that chain several API calls together, the way a real
 * EventHub user session would. Values (event ID, booking ref, seat counts)
 * move between steps via {@link ScenarioContext} — nothing is hardcoded and
 * nothing leaks into a shared static field.
 */
public class E2EFlowTests extends BaseTest {

    @Test(groups = {"smoke", "regression", "e2e"},
            description = "Register -> create event -> book tickets -> verify seats -> cancel -> verify seats restored -> booking is gone")
    public void bookingLifecycle_endToEnd() {
        // Step 1: create an event (organizer side)
        Map<String, Object> eventBody = testData.getMap("events.validEvent");
        int eventId = eventService.create(token, eventBody)
                .verifyStatusCode(201)
                .extract("data.id");
        ScenarioContext.set("eventId", eventId);
        int totalSeats = ((Number) eventBody.get("totalSeats")).intValue();

        // Step 2: confirm the freshly created event starts fully available
        eventService.getById(token, eventId)
                .verifyStatusCode(200)
                .verifyField("data.availableSeats", totalSeats);

        // Step 3: book tickets (customer side) and propagate the booking ID/ref
        Map<String, Object> bookingBody = testData.getMap("bookings.validBooking");
        bookingBody.put("eventId", eventId);
        int quantity = (int) bookingBody.get("quantity");

        var bookingResponse = bookingService.create(token, bookingBody)
                .verifyStatusCode(201)
                .verifyField("data.status", "confirmed");
        int bookingId = bookingResponse.extract("data.id");
        String bookingRef = bookingResponse.extract("data.bookingRef");
        ScenarioContext.set("bookingId", bookingId);
        ScenarioContext.set("bookingRef", bookingRef);

        // Step 4: seats were atomically decremented
        eventService.getById(token, eventId)
                .verifyField("data.availableSeats", totalSeats - quantity);

        // Step 5: the booking is independently retrievable by both ID and reference
        bookingService.getById(token, ScenarioContext.<Integer>get("bookingId"))
                .verifyStatusCode(200)
                .verifyField("data.bookingRef", bookingRef);
        bookingService.getByRef(token, ScenarioContext.get("bookingRef"))
                .verifyStatusCode(200)
                .verifyField("data.id", bookingId);

        // Step 6: cancel the booking
        bookingService.cancel(token, bookingId)
                .verifyStatusCode(200)
                .verifyField("success", true);

        // Step 7: seats are atomically restored...
        eventService.getById(token, eventId)
                .verifyField("data.availableSeats", totalSeats);

        // Step 8: ...and the cancelled booking no longer exists
        bookingService.getById(token, bookingId)
                .verifyStatusCode(404);

        // Cleanup: remove the event created for this scenario
        eventService.delete(token, eventId).verifyStatusCode(200);
    }

    @Test(groups = {"regression", "e2e"},
            description = "Create event -> update it -> verify the update stuck -> delete it -> verify it is gone")
    public void eventLifecycle_createUpdateDelete_endToEnd() {
        int eventId = eventService.create(token, testData.getMap("events.validEvent"))
                .verifyStatusCode(201)
                .extract("data.id");
        ScenarioContext.set("eventId", eventId);

        Map<String, Object> updatedFields = testData.getMap("events.updatedEvent");
        eventService.update(token, eventId, updatedFields)
                .verifyStatusCode(200)
                .verifyField("data.title", updatedFields.get("title"));

        eventService.getById(token, eventId)
                .verifyStatusCode(200)
                .verifyField("data.title", updatedFields.get("title"))
                .verifyField("data.venue", updatedFields.get("venue"));

        eventService.delete(token, eventId).verifyStatusCode(200);

        eventService.getById(token, eventId).verifyStatusCode(404);
    }
}
