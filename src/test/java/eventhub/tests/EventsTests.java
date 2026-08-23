package eventhub.tests;

import eventhub.base.BaseTest;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Coverage for {@code /events} CRUD: positive create/read/update/delete flows,
 * validation failures, the undocumented-but-real 401 when no token is sent,
 * and one JSON schema validation example.
 */
public class EventsTests extends BaseTest {

    @Test(groups = {"regression", "events"}, description = "Listing events without a bearer token is rejected")
    public void getEvents_withoutToken_returns401() {
        eventService.listWithoutToken()
                .verifyStatusCode(401)
                .verifyField("success", false);
    }

    @Test(groups = {"smoke", "regression", "events"}, description = "Creating an event with all required fields succeeds and echoes them back")
    public void createEvent_returns201WithMatchingFields() {
        Map<String, Object> body = testData.getMap("events.validEvent");

        eventService.create(token, body)
                .verifyStatusCode(201)
                .verifyField("success", true)
                .verifyField("data.title", body.get("title"))
                .verifyField("data.city", body.get("city"))
                .verifyField("data.availableSeats", body.get("totalSeats"))
                .verifyFieldExists("data.id");
    }

    @Test(groups = {"regression", "events"}, description = "Creating an event missing every required field fails validation")
    public void createEvent_missingRequiredFields_returns400Validation() {
        eventService.create(token, testData.getMap("events.missingRequiredFieldsEvent"))
                .verifyStatusCode(400)
                .verifyField("success", false)
                .verifyFieldExists("details");
    }

    @Test(groups = {"smoke", "regression", "events"}, description = "A created event can be fetched by its ID and matches the JSON schema")
    public void getEventById_returnsEvent() {
        int id = createEvent(testData.getMap("events.validEvent"));

        eventService.getById(token, id)
                .verifyStatusCode(200)
                .verifyField("data.id", id)
                .verifyJsonSchema("eventhub/schemas/event-schema.json");
    }

    @Test(groups = {"regression", "events"}, description = "Fetching a non-existent event returns 404")
    public void getEventById_notFound_returns404() {
        eventService.getById(token, 999_999_999)
                .verifyStatusCode(404)
                .verifyField("success", false);
    }

    @Test(groups = {"smoke", "regression", "events"}, description = "Updating an event persists the new field values")
    public void updateEvent_returns200WithUpdatedFields() {
        int id = createEvent(testData.getMap("events.validEvent"));
        Map<String, Object> updated = testData.getMap("events.updatedEvent");

        eventService.update(token, id, updated)
                .verifyStatusCode(200)
                .verifyField("success", true)
                .verifyField("data.title", updated.get("title"))
                .verifyField("data.venue", updated.get("venue"))
                .verifyField("data.city", updated.get("city"));

        eventService.getById(token, id)
                .verifyStatusCode(200)
                .verifyField("data.title", updated.get("title"));
    }

    @Test(groups = {"smoke", "regression", "events"}, description = "A deleted event is permanently gone")
    public void deleteEvent_thenGetReturns404() {
        int id = createEvent(testData.getMap("events.validEvent"));

        eventService.delete(token, id)
                .verifyStatusCode(200)
                .verifyField("success", true);

        eventService.getById(token, id)
                .verifyStatusCode(404);
    }

    @Test(groups = {"regression", "events"}, description = "Listing events with a category filter returns only matching events")
    public void listEvents_withCategoryFilter_returnsOnlyMatchingCategory() {
        createEvent(testData.getMap("events.validEvent")); // ensure at least one Workshop event exists

        eventService.list(token, Map.of("category", "Workshop", "limit", 50))
                .verifyStatusCode(200)
                .verifyField("success", true)
                .verifyEachElement("data", "category", "Workshop");
    }

    @Test(groups = {"regression", "events"}, description = "Listing events with a city filter returns only matching events")
    public void listEvents_withCityFilter_returnsOnlyMatchingCity() {
        createEvent(testData.getMap("events.validEvent")); // ensure at least one Bangalore event exists

        eventService.list(token, Map.of("city", "Bangalore", "limit", 50))
                .verifyStatusCode(200)
                .verifyField("success", true)
                .verifyEachElement("data", "city", "Bangalore");
    }

    private int createEvent(Map<String, Object> body) {
        return eventService.create(token, body)
                .verifyStatusCode(201)
                .extract("data.id");
    }
}
