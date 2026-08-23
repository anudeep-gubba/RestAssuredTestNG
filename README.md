# RestAssuredTestNG — Reusable API Framework + EventHub Application

A Java + Rest Assured + TestNG framework, split so the **core is reusable across projects** and only the **EventHub-specific pieces live under `src/test`**:

```
src/main/java/apiframework/...        <- reusable core. Knows nothing about EventHub.
src/test/java/applicationeventhub/... <- EventHub-specific: services, models, auth, tests.
src/test/resources/applicationeventhub/... <- EventHub test data + JSON schemas.
config/                                <- environment properties (base URL, timeouts, report branding).
```

**To reuse this for a different API**: delete `src/test/java/applicationeventhub`, `src/test/resources/applicationeventhub`, and the contents of `config/`; write a new application package (services + models + tests) the same shape as `applicationeventhub`, plus new `config/<env>.properties`. `src/main/java/apiframework` doesn't change.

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
Test Layer        (applicationeventhub.base, applicationeventhub.tests)
     ↓
Service Layer     (applicationeventhub.services — AuthService, EventService, BookingService, HealthService)
     ↓
API Core          (apiframework.core — ApiRequest, ApiClient, ApiResponse, RetryPolicy)
     ↓
Rest Assured
```

### `apiframework` — reusable core (`src/main/java`)

| Package | Responsibility |
|---|---|
| `apiframework.config` | Environment selection (`-Denv=qa\|staging\|prod`) + centralized properties, loaded from a classpath folder named by `-Dconfig.dir` |
| `apiframework.core` | Builds and executes every HTTP call; the only place Rest Assured is touched; fluent `verify*` assertions; retry on idempotent GETs only |
| `apiframework.context` | `ScenarioContext` — thread-local scratch space for chaining values between calls |
| `apiframework.data` | `TestDataManager`/`DataGenerator` — loads JSON test data from a caller-specified folder, resolves `${PLACEHOLDER}` tokens |
| `apiframework.reporting` | ExtentReports wiring, driven automatically off TestNG events; report title/name come from config, not hardcoded |
| `apiframework.exceptions` | `ApiFrameworkException` for framework-level failures |

None of these packages reference EventHub, JSON field names, or endpoint paths.

### `applicationeventhub` — EventHub application (`src/test/java`)

| Package | Responsibility |
|---|---|
| `applicationeventhub.services` | `AuthService`/`EventService`/`BookingService`/`HealthService` — EventHub's actual endpoints |
| `applicationeventhub.auth` | `AuthManager` — registers/caches a per-thread EventHub sandbox user |
| `applicationeventhub.models` | `Event`/`Booking` — typed views of EventHub response bodies |
| `applicationeventhub.base` | `BaseTest` — wires services + test data for every test class |
| `applicationeventhub.tests` | The actual `@Test` classes |

## Why this API shape works well for parallel execution

EventHub gives every registered account a fully isolated data sandbox (its own events and bookings). `AuthManager` exploits that: each test **class** — running on its own thread under `parallel="classes"` — registers its own throwaway user in `@BeforeClass`. That gives complete data isolation for free, with no shared mutable state:

```
Thread 1 → HealthAndConfigTests  → account A
Thread 2 → AuthTests             → account B (+ ad-hoc users per test)
Thread 3 → EventsTests           → account C → its own events
Thread 4 → BookingsTests         → account D → its own events/bookings
```

`ScenarioContext` and `ReportContext` (both in `apiframework`) are `ThreadLocal`-backed for the same reason — no cross-test contamination, no synchronization needed.

## Configuration (`config/` at the project root)

Kept outside `src/` so anyone can find and edit environment values without digging through Maven resource folders:

```
config/
  qa.properties
  staging.properties
  prod.properties
```

Maven copies this folder onto the test classpath at `applicationeventhub/config` (see `pom.xml`'s `<testResources>`), and `-Dconfig.dir=applicationeventhub/config` (set by default in `pom.xml`) tells `ConfigManager` where to look. Each file holds:

```properties
base.url=https://api.eventhub.rahulshettyacademy.com/api
request.timeout.ms=15000
retry.count=2
report.title=EventHub API Automation Report
report.name=EventHub API Automation Framework
```

Reusing the framework for another project: point `config.dir` at that project's config folder (or keep using root `config/` with different values) — no Java changes needed either way.

## Test data

`src/test/resources/applicationeventhub/testdata/*.json` holds named datasets, resolved fresh on every `testData.getMap(...)` call:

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

# Target a different environment (see config/*.properties)
mvn test -Denv=staging
```

Running a single test from an IDE (not through Maven) needs the same two JVM system properties Maven sets automatically: `-Denv=qa -Dconfig.dir=applicationeventhub/config`.

Logs go to `logs/framework.log` (INFO+, console mirrors the same).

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

1. Add/edit a dataset in `src/test/resources/applicationeventhub/testdata/*.json`.
2. Call the relevant `*Service` method from a `@Test` in `src/test/java/applicationeventhub/tests`.
3. Chain with `ScenarioContext.set/get` if a later step needs an earlier value.
4. Assert with `ApiResponse`'s `verify*` methods.
5. Run `mvn test` and open `index.html`.

## Reusing for a different project

1. Delete `src/test/java/applicationeventhub`, `src/test/resources/applicationeventhub`, and the properties in `config/`.
2. Create a new package under `src/test/java` (any name) shaped like `applicationeventhub` was: `services`, `models` (optional), `base`, `tests`.
3. Add `config/<env>.properties` with at least `base.url`.
4. Point `pom.xml`'s `config.dir` testResource `targetPath` and system property at your new package name (or keep the folder name `applicationeventhub` if you'd rather not touch `pom.xml`).
5. `src/main/java/apiframework` needs no changes.
