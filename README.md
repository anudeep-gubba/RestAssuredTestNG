# RestAssuredTestNG — EventHub API Automation Framework

A Java + Rest Assured + TestNG framework for the [EventHub](https://api.eventhub.rahulshettyacademy.com/api/docs/) ticket-booking API. Built so a tester writes **test data + a simple `@Test`**, and gets authentication, request execution, chaining, assertions, and an HTML report for free.

```java
@Test
public void createEvent_returns201WithMatchingFields() {
    Map<String, Object> body = testData.getMap("events.validEvent");

    eventService.create(token, body)
            .verifyStatusCode(201)
            .verifyField("data.title", body.get("title"))
            .verifyFieldExists("data.id");
}
```

No request specs, no header/token plumbing, no manual `extent.log()` calls — those are framework responsibilities.

## Architecture

```
Test Layer        (src/test/java/eventhub/tests, base)
     ↓
Service Layer     (eventhub.services — AuthService, EventService, BookingService, HealthService)
     ↓
API Core          (eventhub.core — ApiRequest, ApiClient, ApiResponse, RetryPolicy)
     ↓
Rest Assured
```

Supporting components, each with one responsibility:

| Package | Responsibility |
|---|---|
| `eventhub.config` | Environment selection (`-Denv=qa\|staging\|prod`) + centralized properties |
| `eventhub.core` | Builds and executes every HTTP call; the only place Rest Assured is touched |
| `eventhub.auth` | Registers/caches a per-thread sandbox user and its JWT |
| `eventhub.context` | `ScenarioContext` — thread-local scratch space for chaining values between calls |
| `eventhub.data` | `TestDataManager` — loads JSON test data, resolves `${PLACEHOLDER}` tokens |
| `eventhub.services` | Business-level operations tests actually call |
| `eventhub.reporting` | ExtentReports wiring, driven automatically off TestNG events |
| `eventhub.models` | Typed `Event`/`Booking` views for `response.as(...)` |
| `eventhub.exceptions` | `ApiFrameworkException` for framework-level failures |

## Why this API shape works well for parallel execution

EventHub gives every registered account a fully isolated data sandbox (its own events and bookings). `AuthManager` exploits that: each test **class** — running on its own thread under `parallel="classes"` — registers its own throwaway user in `@BeforeClass`. That gives complete data isolation for free, with no shared mutable state:

```
Thread 1 → HealthAndConfigTests  → account A
Thread 2 → AuthTests             → account B (+ ad-hoc users per test)
Thread 3 → EventsTests           → account C → its own events
Thread 4 → BookingsTests         → account D → its own events/bookings
```

`ScenarioContext` and `ReportContext` are `ThreadLocal`-backed for the same reason — no cross-test contamination, no synchronization needed.

## Test data

`src/test/resources/testdata/*.json` holds named datasets, resolved fresh on every `testData.getMap(...)` call:

```json
{
  "validEvent": {
    "title": "${RANDOM_TITLE}",
    "eventDate": "${FUTURE_DATE:45}",
    "totalSeats": 25
  }
}
```

Supported placeholders: `${RANDOM_EMAIL}`, `${RANDOM_STRING:n}`, `${RANDOM_PHONE}`, `${RANDOM_TITLE}`, `${FUTURE_DATE:daysAhead}`, `${RANDOM_INT:min-max}`. Add a dataset or a placeholder use by editing JSON — no framework code changes.

## Reporting

`ExtentTestListener` (registered in `testng.xml`) drives ExtentReports automatically: every request/response `ApiClient` makes is buffered per-thread and attached to the report node for the test that made it, along with pass/fail status and the failure stack trace. No test ever calls `createTest()`, `log()`, or `flush()`.

The Spark HTML report is written to **`index.html` at the project root** on every run — open it directly in a browser after `mvn test`.

## Running

```bash
# Full regression (all classes, 4-way parallel)
mvn test

# Fast smoke subset only (@Test(groups = "smoke"))
mvn test -Dsurefire.suiteXmlFiles=testng-smoke.xml

# Target a different environment (see src/main/resources/config/*.properties)
mvn test -Denv=staging
```

Logs go to `logs/framework.log` (INFO+ for `eventhub.*`, console mirrors the same).

## Test coverage

| Class | Covers |
|---|---|
| `HealthAndConfigTests` | `GET /health`, `GET /config` |
| `AuthTests` | register (success, duplicate email, invalid email, short password), login (success, wrong password, unknown user), `GET /auth/me` (with/without token) |
| `EventsTests` | full CRUD, missing-field validation, unauthenticated 401, 404s, category filtering, JSON Schema validation |
| `BookingsTests` | booking creation + seat decrement, excessive-quantity validation, non-existent-event 404, lookup by ID/reference, cancellation + seat restoration, filtering |
| `E2EFlowTests` | chained flows: create event → book → verify seats → cancel → verify restored → booking gone; create → update → delete → verify gone |

A few points where the live API's actual behavior differs from its published docs (verified by hand against `https://api.eventhub.rahulshettyacademy.com/api/docs/` before writing assertions, so tests assert reality, not the spec):

- `/events` and `/bookings` require a bearer token in practice, though the OpenAPI spec doesn't declare `security` on them.
- An unknown login email returns **400** (`"Invalid email or password"`), not the documented 404 — the API intentionally doesn't reveal whether the email exists.
- Booking references aren't always prefixed `EVT-` as the spec's example shows.
- Cancelling a booking (`DELETE /bookings/{id}`) hard-deletes it — a subsequent `GET` returns 404, not a `cancelled` status.
- `price`/`totalPrice` are returned as numeric **strings**, not JSON numbers.

## Extending

1. Add/edit a dataset in `src/test/resources/testdata/*.json`.
2. Call the relevant `*Service` method from a `@Test` in `src/test/java/eventhub/tests`.
3. Chain with `ScenarioContext.set/get` if a later step needs an earlier value.
4. Assert with `ApiResponse`'s `verify*` methods.
5. Run `mvn test` and open `index.html`.
