# RestAssuredTestNG — Reusable API Framework + EventHub Application

## Contents

- [About this framework](#about-this-framework)
- [Project structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Setup](#setup)
- [Commands to run](#commands-to-run)
- [Writing a new test from scratch](#writing-a-new-test-from-scratch)
  - [What to change](#what-to-change)
  - [Worked example](#worked-example)
  - [Adding test data](#adding-test-data)
  - [Adding a service method](#adding-a-service-method)
  - [Adding a new API area](#adding-a-new-api-area)
  - [Chaining values between steps](#chaining-values-between-steps)
- [Test data](#test-data)
- [Secrets](#secrets)
- [Reporting](#reporting)
- [Reference](#reference)
  - [Architecture](#architecture)
  - [No suite XML](#no-suite-xml)
  - [Parallel execution](#parallel-execution)
  - [Configuration](#configuration)
  - [Test coverage](#test-coverage)
  - [Reusing for a different project](#reusing-for-a-different-project)

## About this framework

Java + Rest Assured + TestNG framework for the [EventHub](https://api.eventhub.rahulshettyacademy.com/api/docs/) ticket-booking API.

- **Split**: reusable core (`apiframework`, `src/main`) + EventHub app (`eventhub`, `src/test`). See [Project structure](#project-structure).
- **Free out of the box:**
  - Auth — sandbox user registered per test class.
  - Reporting — auto-captured HTML report. See [Reporting](#reporting).
  - Secrets — never hardcoded, never logged in plaintext. See [Secrets](#secrets).
  - Parallel execution — safe by default. See [Commands to run](#commands-to-run).
  - Zero suite XML — no `testng.xml`. See [No suite XML](#no-suite-xml).

Example test — no request specs, no token plumbing, no manual `extent.log()`:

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

## Project structure

```
RestAssuredTestNG/
├── pom.xml                        build: dependencies, parallel/groups, classpath wiring
├── config/                        environment properties — see Configuration
│   ├── qa.properties
│   ├── staging.properties
│   └── prod.properties
├── secrets/                       gitignored credentials — see Secrets
│   └── secrets.properties.example
├── src/
│   ├── main/
│   │   ├── java/apiframework/     reusable core — no EventHub knowledge
│   │   │   ├── config/             ConfigManager, Environment
│   │   │   ├── core/                ApiRequest, ApiClient, ApiResponse, RetryPolicy
│   │   │   ├── context/             ScenarioContext
│   │   │   ├── data/                TestDataManager, DataGenerator
│   │   │   ├── reporting/           ExtentManager, ExtentTestListener, ReportContext
│   │   │   ├── secrets/             SecretStore
│   │   │   └── exceptions/          ApiFrameworkException
│   │   └── resources/
│   │       ├── logback.xml
│   │       └── META-INF/services/  self-registers the Extent listener
│   └── test/
│       ├── java/eventhub/         EventHub app — the part you'd replace for another API
│       │   ├── services/           AuthService, EventService, BookingService, HealthService
│       │   ├── auth/               AuthManager (sandbox user per thread)
│       │   ├── models/             Event, Booking
│       │   ├── base/               BaseTest
│       │   └── tests/              @Test classes
│       └── resources/eventhub/
│           ├── testdata/           *.json test data — see Test data
│           └── schemas/            JSON Schema files
├── logs/                          framework.log (gitignored)
└── index.html                     generated report, regenerated every run
```

## Prerequisites

- **Java 21+** — `pom.xml` requires it.
- **Maven 3.8+** — verified with 3.9.6.
- **Internet access** — tests hit the live public EventHub sandbox API; no local server/DB.
- **A terminal** — fully CLI-driven; any IDE works too, but isn't required.

## Setup

```bash
git clone <repo-url>
cd RestAssuredTestNG

java -version   # expect 21+
mvn -version    # expect 3.8+

# optional — only if you want a fixed sandbox password instead of an auto-generated one
cp secrets/secrets.properties.example secrets/secrets.properties

mvn clean test-compile   # first build
mvn test                 # first run — writes index.html
```

Open `index.html` in a browser to see the result. That's the whole setup.

## Commands to run

Every option below is a plain `mvn test` CLI flag — no XML to edit.

```bash
# Full regression — parallel=classes, threadCount=4 (defaults)
mvn test

# Only @Test(groups = "smoke") methods
mvn test -Dgroups=smoke

# Exclude a group
mvn test -DexcludedGroups=e2e

# Override parallelism
mvn test -Dparallel=classes -DthreadCount=8
mvn test -Dparallel=none              # sequential

# One class or method
mvn test -Dtest=AuthTests
mvn test -Dtest=AuthTests#login_wrongPassword_returns400

# Different environment (see config/*.properties)
mvn test -Denv=staging

# Combine freely
mvn test -Dgroups=smoke -Denv=staging -DthreadCount=2
```

- IDE runs need the same JVM properties Maven sets by default: `-Denv=qa -Dconfig.dir=eventhub/config -Dsecrets.dir=eventhub/secrets`.
- Logs: `logs/framework.log`.
- Why `parallel=classes` is the safe default: see [Parallel execution](#parallel-execution).

## Writing a new test from scratch

Nothing to register anywhere (see [No suite XML](#no-suite-xml)) — a new `@Test` method just needs to exist.

### What to change

| Adding... | Touch... |
|---|---|
| An assertion on an existing endpoint/dataset | Just the `@Test` method, in `src/test/java/eventhub/tests/` |
| ...with different field values | + a key in `src/test/resources/eventhub/testdata/*.json` — see [Adding test data](#adding-test-data) |
| A call to an endpoint with no service method yet | + a method in `src/test/java/eventhub/services/` — see [Adding a service method](#adding-a-service-method) |
| A whole new API area | New `*Service` + `testdata/*.json` (optional) + `*Tests.java extends BaseTest` — see [Adding a new API area](#adding-a-new-api-area) |

### Worked example

Real test added to `EventsTests.java`: `GET /events` filters by `city`, same as `category` (already tested), but untested. **One file changed, zero new files** — `events.validEvent` already sets `city: "Bangalore"`.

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

```bash
mvn test -Dtest=EventsTests#listEvents_withCityFilter_returnsOnlyMatchingCity
```

Open `index.html` — the test appears with its request/response history automatically.

### Adding test data

Add a key in the relevant `testdata/*.json` file:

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

Reference it: `testData.getMap("events.mumbaiEvent")`. Placeholders: see [Test data](#test-data).

### Adding a service method

Same shape every time — build an `ApiRequest`, run it through `apiClient.execute(...)`:

```java
public ApiResponse getById(String token, int id) {
    return apiClient.execute(ApiRequest.get("/events/{id}").bearerToken(token).pathParam("id", id));
}
```

### Adding a new API area

For a new base path (e.g. `/payments`):

1. `eventhub/services/YourThingService.java` — same shape as `EventService`.
2. `eventhub/testdata/yourthing.json` — if you need request bodies.
3. `eventhub/tests/YourThingTests.java extends BaseTest` — wire it into `BaseTest`, write `@Test` methods.

No suite XML, no registration — it runs the moment the class exists.

### Chaining values between steps

`ScenarioContext.set("key", value)` / `ScenarioContext.<Type>get("key")` — `ThreadLocal`-backed, safe across parallel classes. Full examples: `E2EFlowTests`.

## Test data

`src/test/resources/eventhub/testdata/*.json` — named datasets, resolved fresh on every `testData.getMap(...)` call:

```json
{
  "validEvent": {
    "title": "${RANDOM_TITLE}",
    "eventDate": "${FUTURE_DATE:45}",
    "totalSeats": 25
  }
}
```

Placeholders:

- `${RANDOM_EMAIL}`
- `${RANDOM_STRING:n}`
- `${RANDOM_PHONE}`
- `${RANDOM_TITLE}`
- `${FUTURE_DATE:daysAhead}`
- `${RANDOM_INT:min-max}`

Just edit JSON — no code changes. Worked example: [Adding test data](#adding-test-data).

## Secrets

`apiframework.secrets.SecretStore` — credentials never hardcoded, never committed, never logged in plaintext.

**Where they live** (root-level `secrets/`, gitignored, mapped to `eventhub/secrets` on the classpath):

- `secrets/secrets.properties.example` — tracked, documents keys, no real values.
- `secrets/secrets.properties` — gitignored, real local values.
- `secrets/<env>.secrets.properties` — gitignored, per-environment override.

**Lookup order** for a key, e.g. `sandboxUser.password`:

1. Env var — `SANDBOXUSER_PASSWORD`
2. JVM system property — `-DsandboxUser.password=...`
3. The properties file(s) above

**Usage in code:**

```java
String password = secretStore.getOptional("sandboxUser.password", "<fallback default>");
String apiKey   = secretStore.getRequired("payments.apiKey"); // throws if missing everywhere
```

- `AuthManager` uses `getOptional` for the sandbox password — random by default, override with:
  ```bash
  mvn test -Dtest=AuthTests -DsandboxUser.password='Some@Fixed123'
  ```
- **Redaction is automatic**: `ApiClient` runs every request/response body through `SecretStore.redact(...)` before it reaches the report or log — masks `password`/`token`/`secret`/API keys/bearer tokens. Search `index.html` for `REDACTED` to see it.

## Reporting

- `ExtentTestListener` self-registers (see [No suite XML](#no-suite-xml)) and drives ExtentReports automatically — every request/response, pass/fail, and failure stack trace, with no test ever calling `createTest()`/`log()`/`flush()`.
- Written to **`index.html`** at the project root, every run.
- Sensitive fields redacted first — see [Secrets](#secrets).

## Reference

Deeper internals — not required to get started.

### Architecture

```
Test Layer        (eventhub.base, eventhub.tests)
     ↓
Service Layer     (eventhub.services)
     ↓
API Core          (apiframework.core)
     ↓
Rest Assured
```

**`apiframework`** (`src/main/java`) — no EventHub knowledge anywhere in it:

- `config` — environment selection + properties, folder set by `-Dconfig.dir`.
- `core` — the only place Rest Assured is touched; fluent `verify*` assertions; retries idempotent GETs.
- `context` — `ScenarioContext`, thread-local chaining.
- `data` — `TestDataManager`/`DataGenerator`, JSON test data + `${PLACEHOLDER}` resolution.
- `reporting` — ExtentReports wiring; title/name from config.
- `secrets` — `SecretStore`.
- `exceptions` — `ApiFrameworkException`.

**`eventhub`** (`src/test/java`) — the EventHub-specific application:

- `services` — `AuthService`/`EventService`/`BookingService`/`HealthService`.
- `auth` — `AuthManager`, per-thread sandbox user.
- `models` — `Event`/`Booking`.
- `base` — `BaseTest`.
- `tests` — the `@Test` classes.

### No suite XML

No `testng.xml` anywhere:

- **Discovery** — Surefire's default `**/*Tests.java` pattern finds every class.
- **Listener** — self-registers via `META-INF/services/org.testng.ITestNGListener` (ServiceLoader), no `@Listeners` annotation needed.
- **Parallelism/groups** — plain CLI flags. See [Commands to run](#commands-to-run).

### Parallel execution

Every EventHub account has an isolated data sandbox. Each test **class** runs on its own thread (`parallel=classes`, the default) and registers its own throwaway user in `@BeforeClass` — free data isolation, no shared state:

```
Thread 1 → HealthAndConfigTests  → account A
Thread 2 → AuthTests             → account B
Thread 3 → EventsTests           → account C → its own events
Thread 4 → BookingsTests         → account D → its own events/bookings
```

- `ScenarioContext`/`ReportContext` are `ThreadLocal`-backed for the same reason.
- **Stick to `parallel=classes`**: `AuthManager` caches the sandbox user per thread in `@BeforeClass`, so `parallel=methods` would split one class's methods across threads, each registering its own user — breaking assumptions like "the event this class created is still visible."

### Configuration

Root-level `config/` (`qa.properties`, `staging.properties`, `prod.properties`):

```properties
base.url=https://api.eventhub.rahulshettyacademy.com/api
request.timeout.ms=15000
retry.count=2
report.title=EventHub API Automation Report
report.name=EventHub API Automation Framework
```

- Mapped to `eventhub/config` on the test classpath; `-Dconfig.dir` (defaulted in `pom.xml`) tells `ConfigManager` where to look.
- Other project: point `config.dir` elsewhere, or reuse `config/` with different values — no Java changes.

### Test coverage

| Class | Covers |
|---|---|
| `HealthAndConfigTests` | `GET /health`, `GET /config` |
| `AuthTests` | register (success, duplicate email, invalid email, short password), login (success, wrong password, unknown user), `GET /auth/me` (with/without token) |
| `EventsTests` | full CRUD, missing-field validation, unauthenticated 401, 404s, category/city filtering, JSON Schema |
| `BookingsTests` | booking + seat decrement, excessive-quantity validation, non-existent-event 404, lookup by ID/reference, cancel + seat restore, filtering |
| `E2EFlowTests` | create event → book → verify seats → cancel → verify restored → booking gone; create → update → delete → verify gone |

Where the live API differs from its published docs (tests assert reality, not the spec):

- `/events`/`/bookings` require a bearer token, though the spec doesn't declare `security` on them.
- Unknown login email → **400**, not the documented 404.
- Booking refs aren't always prefixed `EVT-`.
- Cancelling a booking hard-deletes it — `GET` after returns 404, not `cancelled`.
- `price`/`totalPrice` are numeric **strings**, not JSON numbers.

### Reusing for a different project

1. Delete `src/test/java/eventhub`, `src/test/resources/eventhub`, and the properties in `config/`/`secrets/`.
2. New package under `src/test/java`, shaped like `eventhub`: `services`, `models` (optional), `base`, `tests`.
3. `config/<env>.properties` with at least `base.url`; `secrets/secrets.properties` for real credentials.
4. Point `pom.xml`'s `config.dir`/`secrets.dir` at your new package name (or keep `eventhub`).
5. `src/main/java/apiframework` — no changes needed.
