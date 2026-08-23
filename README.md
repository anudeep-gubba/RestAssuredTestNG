# RestAssuredTestNG — Reusable API Framework + EventHub Application

A Java + Rest Assured + TestNG framework, split so the **core is reusable across projects** and only the **EventHub-specific pieces live under `src/test`**.

```
src/main/java/apiframework/...   <- reusable core. Knows nothing about EventHub.
src/test/java/eventhub/...       <- EventHub-specific: services, models, auth, tests.
src/test/resources/eventhub/...  <- EventHub test data + JSON schemas.
config/                          <- environment properties (base URL, timeouts, report branding).
secrets/                         <- credentials, gitignored except the .example template.
```

A test reads like this — no request specs, no header/token plumbing, no manual `extent.log()` calls, because those are framework responsibilities:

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

## Contents

- [Architecture](#architecture)
  - [Reusable core — apiframework](#reusable-core-apiframework)
  - [EventHub application — eventhub](#eventhub-application-eventhub)
- [No suite XML](#no-suite-xml)
- [Parallel execution](#parallel-execution)
- [Configuration](#configuration)
- [Secrets](#secrets)
- [Test data](#test-data)
- [Reporting](#reporting)
- [Running tests](#running-tests)
- [Test coverage](#test-coverage)
- [Writing a new test](#writing-a-new-test)
  - [What to change](#what-to-change)
  - [Worked example](#worked-example)
  - [Adding test data](#adding-test-data)
  - [Adding a service method](#adding-a-service-method)
  - [Adding a new API area](#adding-a-new-api-area)
  - [Chaining values between steps](#chaining-values-between-steps)
- [Reusing for a different project](#reusing-for-a-different-project)

## Architecture

```
Test Layer        (eventhub.base, eventhub.tests)
     ↓
Service Layer     (eventhub.services — AuthService, EventService, BookingService, HealthService)
     ↓
API Core          (apiframework.core — ApiRequest, ApiClient, ApiResponse, RetryPolicy)
     ↓
Rest Assured
```

### Reusable core (apiframework)

Lives in `src/main/java`. None of these packages reference EventHub, JSON field names, or endpoint paths.

- **`apiframework.config`** — environment selection (`-Denv=qa|staging|prod`) + centralized properties, loaded from a classpath folder named by `-Dconfig.dir`. See [Configuration](#configuration).
- **`apiframework.core`** — builds and executes every HTTP call; the only place Rest Assured is touched; fluent `verify*` assertions; retry on idempotent GETs only.
- **`apiframework.context`** — `ScenarioContext`, thread-local scratch space for chaining values between calls. See [Chaining values between steps](#chaining-values-between-steps).
- **`apiframework.data`** — `TestDataManager`/`DataGenerator`, loads JSON test data from a caller-specified folder and resolves `${PLACEHOLDER}` tokens. See [Test data](#test-data).
- **`apiframework.reporting`** — ExtentReports wiring, driven automatically off TestNG events; report title/name come from config, not hardcoded. See [Reporting](#reporting).
- **`apiframework.secrets`** — `SecretStore`, resolves credentials from env vars/system properties/gitignored files, and redacts sensitive fields before anything reaches a report or log. See [Secrets](#secrets).
- **`apiframework.exceptions`** — `ApiFrameworkException` for framework-level failures.

### EventHub application (eventhub)

Lives in `src/test/java`. This is the only EventHub-specific part of the project.

- **`eventhub.services`** — `AuthService`/`EventService`/`BookingService`/`HealthService`, EventHub's actual endpoints.
- **`eventhub.auth`** — `AuthManager`, registers/caches a per-thread EventHub sandbox user.
- **`eventhub.models`** — `Event`/`Booking`, typed views of EventHub response bodies.
- **`eventhub.base`** — `BaseTest`, wires services + test data for every test class.
- **`eventhub.tests`** — the actual `@Test` classes.

## No suite XML

There is no `testng.xml`, or any suite XML file, anywhere in this project:

- **Test discovery** — Surefire's own default include patterns (`**/*Tests.java`) pick up every test class automatically. Add a new `@Test` class under `eventhub.tests` and it runs on the next `mvn test`; nothing to register.
- **Listener registration** — the Extent listener self-registers via a `META-INF/services/org.testng.ITestNGListener` file shipped inside `apiframework` (`src/main/resources`). TestNG's `ServiceLoader` picks it up automatically. No `<listeners>` block, no `@Listeners` annotation on any test class.
- **Parallelism and group filtering** — plain Maven/Surefire CLI flags (`-Dparallel`, `-DthreadCount`, `-Dgroups`, `-DexcludedGroups`). See [Running tests](#running-tests) and [Parallel execution](#parallel-execution).

## Parallel execution

EventHub gives every registered account a fully isolated data sandbox (its own events and bookings). `AuthManager` exploits that: each test **class** — running on its own thread under `parallel=classes` (the default, see [Running tests](#running-tests)) — registers its own throwaway user in `@BeforeClass`. That gives complete data isolation for free, with no shared mutable state:

```
Thread 1 → HealthAndConfigTests  → account A
Thread 2 → AuthTests             → account B (+ ad-hoc users per test)
Thread 3 → EventsTests           → account C → its own events
Thread 4 → BookingsTests         → account D → its own events/bookings
```

- `ScenarioContext` and `ReportContext` (both in `apiframework`) are `ThreadLocal`-backed for the same reason — no cross-test contamination, no synchronization needed.
- **Stick to `-Dparallel=classes`** (the default). `AuthManager`'s sandbox user is cached per-thread in `@BeforeClass`, so `-Dparallel=methods` would let methods of the same class land on different threads and each register its own user instead of sharing one — breaking assumptions like "the event this class created earlier is still visible."

## Configuration

Root-level `config/`, kept outside `src/` so anyone can find and edit environment values without digging through Maven resource folders:

- `config/qa.properties`
- `config/staging.properties`
- `config/prod.properties`

Each file holds:

```properties
base.url=https://api.eventhub.rahulshettyacademy.com/api
request.timeout.ms=15000
retry.count=2
report.title=EventHub API Automation Report
report.name=EventHub API Automation Framework
```

- Maven copies this folder onto the test classpath at `eventhub/config` (see `pom.xml`'s `<testResources>`).
- `-Dconfig.dir=eventhub/config` (set by default in `pom.xml`) tells `ConfigManager` where to look.
- Reusing the framework for another project: point `config.dir` at that project's config folder (or keep root `config/` with different values) — no Java changes needed either way.

## Secrets

`apiframework.secrets.SecretStore` handles anything sensitive (credentials, API keys, tokens) so it's never hardcoded, never committed, and never printed in plaintext. Root-level `secrets/`, gitignored:

- `secrets/secrets.properties.example` — tracked in git; documents the expected keys, no real values.
- `secrets/secrets.properties` — gitignored; your real local values, if any.
- `secrets/<env>.secrets.properties` — gitignored; optional per-environment override.

Lookup order for a key, e.g. `sandboxUser.password`:

1. **Environment variable** — `SANDBOXUSER_PASSWORD`
2. **JVM system property** — `-DsandboxUser.password=...`
3. **The properties file(s)** above

Prefer env vars/system properties in CI; use the file only for local runs. Like `config/`, this folder is mapped onto the test classpath at `eventhub/secrets` (`-Dsecrets.dir=eventhub/secrets`, set by default in `pom.xml`).

- `AuthManager` uses this for the sandbox user's password: `secretStore.getOptional("sandboxUser.password", <a fresh random one>)`. Nothing has to be configured — a random password is generated per thread by default — but a fixed one can be supplied when a test environment needs deterministic/audited credentials.
- **Redaction**: every request/response body `ApiClient` writes into the Extent report or log runs through `SecretStore.redact(...)` first, which masks `password`, `token`, `secret`, API keys, and bearer tokens wherever they appear as JSON fields. This is what keeps the JWTs EventHub returns on login/register, and the passwords sent to it, out of the committed `index.html`.

## Test data

`src/test/resources/eventhub/testdata/*.json` holds named datasets, resolved fresh on every `testData.getMap(...)` call:

```json
{
  "validEvent": {
    "title": "${RANDOM_TITLE}",
    "eventDate": "${FUTURE_DATE:45}",
    "totalSeats": 25
  }
}
```

Supported placeholders:

- `${RANDOM_EMAIL}`
- `${RANDOM_STRING:n}`
- `${RANDOM_PHONE}`
- `${RANDOM_TITLE}`
- `${FUTURE_DATE:daysAhead}`
- `${RANDOM_INT:min-max}`

Add a dataset or a placeholder use by editing JSON — no framework code changes. See [Adding test data](#adding-test-data) for a worked example.

## Reporting

- `ExtentTestListener` (self-registered, see [No suite XML](#no-suite-xml)) drives ExtentReports automatically: every request/response `ApiClient` makes is buffered per-thread and attached to the report node for the test that made it, along with pass/fail status and the failure stack trace.
- No test ever calls `createTest()`, `log()`, or `flush()`.
- The Spark HTML report is written to **`index.html` at the project root** on every run — open it directly in a browser after `mvn test`.

## Running tests

Everything below is a plain `mvn test` CLI flag — no suite XML file to edit for any of it.

```bash
# Full regression — every *Tests.java class, parallel=classes thread-count=4 (the defaults)
mvn test

# Only @Test(groups = "smoke") methods, across all classes
mvn test -Dgroups=smoke

# Everything except a group
mvn test -DexcludedGroups=e2e

# Override parallelism (defaults: parallel=classes, threadCount=4 — set in pom.xml <properties>)
mvn test -Dparallel=classes -DthreadCount=8
mvn test -Dparallel=none              # sequential

# Run one class or method (standard Surefire -Dtest, works as usual)
mvn test -Dtest=AuthTests
mvn test -Dtest=AuthTests#login_wrongPassword_returns400

# Target a different environment (see config/*.properties)
mvn test -Denv=staging

# Combine freely
mvn test -Dgroups=smoke -Denv=staging -Dparallel=classes -DthreadCount=2
```

- Running a single test from an IDE (not through Maven) needs the same JVM system properties Maven sets automatically: `-Denv=qa -Dconfig.dir=eventhub/config -Dsecrets.dir=eventhub/secrets`. The Extent listener still self-registers via `ServiceLoader` either way.
- Logs go to `logs/framework.log` (INFO+, console mirrors the same).

## Test coverage

| Class | Covers |
|---|---|
| `HealthAndConfigTests` | `GET /health`, `GET /config` |
| `AuthTests` | register (success, duplicate email, invalid email, short password), login (success, wrong password, unknown user), `GET /auth/me` (with/without token) |
| `EventsTests` | full CRUD, missing-field validation, unauthenticated 401, 404s, category/city filtering, JSON Schema validation |
| `BookingsTests` | booking creation + seat decrement, excessive-quantity validation, non-existent-event 404, lookup by ID/reference, cancellation + seat restoration, filtering |
| `E2EFlowTests` | chained flows: create event → book → verify seats → cancel → verify restored → booking gone; create → update → delete → verify gone |

A few points where the live API's actual behavior differs from its published docs (verified by hand against `https://api.eventhub.rahulshettyacademy.com/api/docs/` before writing assertions, so tests assert reality, not the spec):

- `/events` and `/bookings` require a bearer token in practice, though the OpenAPI spec doesn't declare `security` on them.
- An unknown login email returns **400** (`"Invalid email or password"`), not the documented 404 — the API intentionally doesn't reveal whether the email exists.
- Booking references aren't always prefixed `EVT-` as the spec's example shows.
- Cancelling a booking (`DELETE /bookings/{id}`) hard-deletes it — a subsequent `GET` returns 404, not a `cancelled` status.
- `price`/`totalPrice` are returned as numeric **strings**, not JSON numbers.

## Writing a new test

There's no suite file to register anything in (see [No suite XML](#no-suite-xml)) — a new `@Test` method just needs to exist to run on the next `mvn test`.

### What to change

Which file(s) you touch depends on how much of what you need already exists:

| What you're adding | File(s) to touch |
|---|---|
| An assertion on an endpoint/dataset the framework already exercises | Just the `@Test` method, in the matching class under `src/test/java/eventhub/tests/` |
| The same, but with different field values | + a new key in the matching `src/test/resources/eventhub/testdata/*.json` file — see [Adding test data](#adding-test-data) |
| A call to an endpoint no `*Service` method wraps yet | + a method on the matching class in `src/test/java/eventhub/services/` — see [Adding a service method](#adding-a-service-method) |
| A whole new area of the API | A new `*Service` class, optionally a new `testdata/*.json` file, and a new `*Tests.java extends BaseTest` class — see [Adding a new API area](#adding-a-new-api-area) |

### Worked example

A real test added to `EventsTests.java` — `GET /events` supports filtering by `city` the same way it does by `category` (already tested), but nothing exercised it yet.

- It needed **one file changed, zero new files**, because `events.validEvent` in the test data already sets `city: "Bangalore"`.

**`src/test/java/eventhub/tests/EventsTests.java`** — add a method next to the existing category-filter test:

```java
@Test(groups = {"regression", "events"}, description = "Listing events with a city filter returns only matching events")
public void listEvents_withCityFilter_returnsOnlyMatchingCity() {
    createEvent(testData.getMap("events.validEvent")); // ensure at least one Bangalore event exists

    eventService.list(token, Map.of("city", "Bangalore", "limit", 50))
            .verifyStatusCode(200)
            .verifyField("success", true)
            .verifyEachElement("data", "city", "Bangalore");
}
```

Run just that one method, then the whole class:

```bash
mvn test -Dtest=EventsTests#listEvents_withCityFilter_returnsOnlyMatchingCity
mvn test -Dtest=EventsTests
```

Open `index.html` — the new test shows up automatically with its request/response history, no reporting code written.

### Adding test data

Add a key next to the others in the relevant `testdata/*.json` file — e.g. in `events.json`:

```json
"mumbaiEvent": {
  "title": "${RANDOM_TITLE}",
  "category": "Concert",
  "venue": "NSCI Dome",
  "city": "Mumbai",
  "eventDate": "${FUTURE_DATE:30}",
  "price": 999,
  "totalSeats": 100
}
```

- Reference it the same way: `testData.getMap("events.mumbaiEvent")`.
- Placeholders available: see [Test data](#test-data).

### Adding a service method

Add one to the matching class in `src/test/java/eventhub/services/` — every method follows the same shape (build an `ApiRequest`, hand it to `apiClient.execute(...)`), e.g. `EventService.getById`:

```java
public ApiResponse getById(String token, int id) {
    return apiClient.execute(ApiRequest.get("/events/{id}").bearerToken(token).pathParam("id", id));
}
```

### Adding a new API area

For a whole new base path (e.g. `/payments`):

1. `src/test/java/eventhub/services/YourThingService.java` — same shape as `EventService`.
2. `src/test/resources/eventhub/testdata/yourthing.json` — if you need request bodies.
3. `src/test/java/eventhub/tests/YourThingTests.java extends BaseTest` — wire `yourThingService = new YourThingService(apiClient)` into `BaseTest` alongside the others, then write `@Test` methods.

No suite XML, no listener registration, nothing else — it's picked up the moment the class exists.

### Chaining values between steps

Use `ScenarioContext.set("key", value)` / `ScenarioContext.<Type>get("key")` when a later call in the same test needs a value from an earlier one:

- See `E2EFlowTests` for full examples.
- It's `ThreadLocal`-backed, so parallel test classes never collide — see [Parallel execution](#parallel-execution).

## Reusing for a different project

1. Delete `src/test/java/eventhub`, `src/test/resources/eventhub`, and the properties in `config/`/`secrets/`.
2. Create a new package under `src/test/java` (any name) shaped like `eventhub` was: `services`, `models` (optional), `base`, `tests`.
3. Add `config/<env>.properties` with at least `base.url`; add `secrets/secrets.properties` (or env vars) for any real credentials.
4. Point `pom.xml`'s `config.dir`/`secrets.dir` testResource `targetPath`s and system properties at your new package name (or keep the folder name `eventhub` if you'd rather not touch `pom.xml`).
5. `src/main/java/apiframework` needs no changes.
