# RestAssuredTestNG

A **generic, beginner-friendly API automation framework** built with:

- Java
- Rest Assured
- TestNG
- Maven
- A built-in HTML report (no external reporting library — see [Reporting](#11-reporting))

The framework keeps API tests simple by handling common work such as request execution, test data, authentication support, API chaining, configuration, logging, and reporting.

---

## Table of Contents

- [1. Framework Flow](#1-framework-flow)
- [2. Project Structure](#2-project-structure)
- [3. Prerequisites](#3-prerequisites)
- [4. Setup](#4-setup)
- [5. Creating a New API Test](#5-creating-a-new-api-test)
  - [Step 1 — Identify the API](#step-1--identify-the-api)
  - [Step 2 — Add Test Data](#step-2--add-test-data)
  - [Step 3 — Create or Reuse a Service Method](#step-3--create-or-reuse-a-service-method)
  - [Step 4 — Create the Test Class](#step-4--create-the-test-class)
  - [Step 5 — Write the Test](#step-5--write-the-test)
  - [Step 6 — Add Positive and Negative Scenarios](#step-6--add-positive-and-negative-scenarios)
  - [Step 7 — API Chaining](#step-7--api-chaining)
  - [Step 8 — Add Schema Validation When Required](#step-8--add-schema-validation-when-required)
  - [Step 9 — Run the Test](#step-9--run-the-test)
  - [New Test — Quick Flow](#new-test--quick-flow)
- [8. API Chaining](#8-api-chaining)
- [9. Authentication](#9-authentication)
- [10. Assertions](#10-assertions)
- [11. Reporting](#11-reporting)
- [12. Configuration](#12-configuration)
- [13. Secrets](#13-secrets)
- [14. Running Tests](#14-running-tests)
- [15. Recommended Test Structure](#15-recommended-test-structure)
- [16. Best Practices](#16-best-practices)
- [17. Adding a Test — Quick Checklist](#17-adding-a-test--quick-checklist)
- [Final Principle](#final-principle)

---

## 1. Framework Flow

```text
TestNG Test
    ↓
Service Layer
    ↓
API Core
    ↓
Rest Assured
    ↓
API
    ↓
Response / Assertions
    ↓
HTML Report
```

The important rule is:

> **Test code describes what to test. Framework code handles how the API call is executed.**

---

## 2. Project Structure

```text
RestAssuredTestNG/
│
├── pom.xml
├── config/
│   ├── qa.properties
│   ├── staging.properties
│   └── prod.properties
│
├── secrets/
│   └── secrets.properties.example
│
├── src/
│   ├── main/java/apiframework/
│   │   ├── config/          # Configuration
│   │   ├── core/            # API request/response handling
│   │   ├── context/         # API chaining / scenario data
│   │   ├── data/            # Test data handling
│   │   ├── exceptions/      # Framework exceptions
│   │   ├── reporting/       # Custom HTML report (dashboard, module grouping, Expected/Actual)
│   │   └── secrets/         # Secret handling
│   │
│   └── test/
│       ├── java/<application>/
│       │   ├── auth/        # Authentication
│       │   ├── base/        # Base test
│       │   ├── models/      # POJOs when required
│       │   ├── services/    # API operations
│       │   └── tests/       # TestNG tests
│       │
│       └── resources/<application>/
│           ├── testdata/    # Test data
│           └── schemas/     # JSON schemas
│
└── reports/
    └── index.html            # HTML report
```

### Where should I work?

For normal API test development, mainly work in:

```text
src/test/java/
src/test/resources/
config/
```

Avoid modifying `src/main/java/apiframework` unless framework functionality needs to be changed.

---

## 3. Prerequisites

- Java 21+
- Maven 3.8+
- Access to the API under test

Verify:

```bash
java -version
mvn -version
```

---

## 4. Setup

```bash
git clone <repository-url>
cd RestAssuredTestNG

mvn clean test-compile
mvn test
```

After execution, open:

```text
reports/index.html
```

to view the report.

---

# 5. Creating a New API Test

Adding a new API test normally requires **3 things**:

```text
1. Test Data
2. Service Method
3. Test Method
```

You normally **do not need to modify the framework core**.

---

## Step 1 — Identify the API

Before writing code, identify:

```text
HTTP Method
Endpoint
Headers
Authentication
Path Parameters
Query Parameters
Request Body
Expected Response
```

Example:

```text
POST /users

Request:
{
  "name": "Test User",
  "email": "test@example.com"
}

Expected:
Status = 201
Response contains id
Response contains name
```

---

## Step 2 — Add Test Data

If the API requires a request body, add the data under:

```text
src/test/resources/<application>/testdata/
```

Example:

```text
testdata/
└── users.json
```

```json
{
  "validUser": {
    "name": "Test User",
    "email": "${RANDOM_EMAIL}"
  },
  "invalidUser": {
    "name": "",
    "email": "invalid-email"
  }
}
```

Load the data in the test:

```java
Map<String, Object> user =
        testData.getMap("users.validUser");
```

### Why external test data?

Instead of hardcoding request data in Java, keep it in the test-data files.

Benefits:

- Reusable data
- Easier maintenance
- Positive and negative datasets
- Dynamic values
- Cleaner tests

---

## Step 3 — Create or Reuse a Service Method

API operations belong in the service layer:

```text
src/test/java/<application>/services/
```

Before creating a new method, **check whether the required service method already exists**.

Example:

```java
public ApiResponse create(Map<String, Object> body) {

    return apiClient.execute(
            ApiRequest.post("/users")
                    .body(body)
    );
}
```

The service contains **how to call the API**.

The test contains **what to verify**.

```text
UserService
    ↓
How do I call the API?

UserTests
    ↓
What should happen?
```

---

## Step 4 — Create the Test Class

Create the test under:

```text
src/test/java/<application>/tests/
```

Example:

```text
tests/
└── UserTests.java
```

Extend the project's `BaseTest` so the test can use the common framework setup.

```java
public class UserTests extends BaseTest {
}
```

---

## Step 5 — Write the Test

A typical test should be small and readable:

```java
@Test(
    groups = {"smoke", "regression"},
    description = "Creating a valid user succeeds"
)
public void createUser_returns201() {

    Map<String, Object> user =
            testData.getMap("users.validUser");

    userService.create(token, user)
            .verifyStatusCode(201)
            .verifyFieldExists("id")
            .verifyField("name", user.get("name"));
}
```

The test should not contain repeated:

- Rest Assured setup
- Authentication implementation
- Request specification
- Environment configuration
- Reporting code
- Low-level logging

The framework handles these responsibilities.

---

## Step 6 — Add Positive and Negative Scenarios

Keep important scenarios as separate tests.

### Positive

```java
@Test
public void createUser_validData_returns201() {

    Map<String, Object> user =
            testData.getMap("users.validUser");

    userService.create(token, user)
            .verifyStatusCode(201)
            .verifyFieldExists("id");
}
```

### Negative

```java
@Test
public void createUser_invalidData_returns400() {

    Map<String, Object> user =
            testData.getMap("users.invalidUser");

    userService.create(token, user)
            .verifyStatusCode(400)
            .verifyField("success", false);
}
```

This makes failures easier to understand and maintain.

---

## Step 7 — API Chaining

When one API depends on data generated by another:

```text
Create User
    ↓
Extract User ID
    ↓
Use User ID
    ↓
Get / Update / Delete User
```

Example:

```java
int userId = userService.create(token, user)
        .verifyStatusCode(201)
        .extract("data.id");
```

Then:

```java
userService.getById(token, userId)
        .verifyStatusCode(200)
        .verifyField("data.id", userId);
```

For values shared between API calls, use the scenario context rather than shared static variables.

---

## Step 8 — Add Schema Validation When Required

Store schemas under:

```text
src/test/resources/<application>/schemas/
```

Example:

```text
schemas/
└── user-schema.json
```

Use schema validation when the **response structure/contract** needs to be verified.

---

## Step 9 — Run the Test

Run the complete suite:

```bash
mvn test
```

Run one class:

```bash
mvn test -Dtest=UserTests
```

Run one test:

```bash
mvn test -Dtest=UserTests#createUser_returns201
```

Run against a specific environment:

```bash
mvn test -Dtest=UserTests -Denv=qa
```

After execution, check the HTML report.

---

## New Test — Quick Flow

```text
Identify API
    ↓
Add test data if required
    ↓
Check existing service
    ↓
Create service method if required
    ↓
Create TestNG test
    ↓
Add assertions
    ↓
Add chaining/schema if required
    ↓
Run test
    ↓
Check the HTML report
```

### Remember

When adding a new API test, you normally work only in:

```text
src/test/java/
    ├── services/
    └── tests/

src/test/resources/
    ├── testdata/
    └── schemas/
```

**Do not modify the reusable framework core unless the framework itself needs new functionality.**

---

# 8. API Chaining

Values generated by one API can be used by another API.

Example:

```text
Create User
    ↓
Get User ID
    ↓
Store ID
    ↓
Get User
    ↓
Update User
```

Store:

```java
scenarioContext.set("userId", userId);
```

Retrieve:

```java
Integer userId =
        scenarioContext.get("userId");
```

Scenario data is isolated for parallel execution.

---

# 9. Authentication

Authentication is handled outside individual test methods whenever possible.

The framework supports common patterns such as:

- Bearer token
- API key
- Basic authentication
- OAuth-based flows

Tests should not contain repeated token-generation logic.

---

# 10. Assertions

Use readable API assertions:

```java
response
        .verifyStatusCode(200)
        .verifyFieldExists("id")
        .verifyField("status", "ACTIVE");
```

Common validations:

- Status code
- Response fields
- JSONPath
- Headers
- Response time
- JSON Schema

---

# 11. Reporting

The framework writes its own lightweight HTML report — a Newman/Postman-style
dashboard, built from scratch with no third-party reporting library as a dependency.

```text
reports/index.html
```

### What the report shows

- **Summary cards** — total tests, passed, failed, skipped, total duration
- **Performance summary** — average response time, total API calls, slowest call
- **Tests grouped by module** (Authentication, Events, Bookings, ...), derived
  automatically from each test's domain tag (`groups = {..., "events"}`)
- **One collapsed row per test** — `✓ createEvent_returns201  POST /events  201  120 ms`
  — click a row to expand it
- Inside each expanded row:
  - **Request** — headers (`Authorization` always masked) and body, collapsed by
    default, with a Copy button
  - **Response** — body, collapsed by default, with a Copy button
  - **Validations** — every `verify*` check, individually, as a plain
    **Expected / Actual** pair instead of a technical assertion sentence, so a test
    with several assertions shows exactly which one failed
- **Search** — filter by test name or endpoint
- **Tag filters** — `smoke`, `regression`, and every module tag

### Status pills are informational, not pass/fail

An HTTP status code pill (`200`, `400`, `404`, `500`, ...) is colored by status
*class* only — it is not the test's pass/fail signal. A test that deliberately
asserts a `400`/`404` response is exactly as green as one asserting `200`; only the
Validations section and the row's own check/cross icon reflect actual outcomes.

### Overwrite vs. timestamped reports

Each `config/<env>.properties` sets:

```properties
report.overwrite=true
```

`true` (the shipped default) means every run overwrites the same `reports/index.html`
— simplest when each run's report is already archived elsewhere (e.g. a CI artifact
upload). Set it to `false` to keep each run's report instead — every run then gets
its own timestamped file:

```text
reports/report-20260824-010659.html
```

---

# 12. Configuration

Environment-specific values are stored in:

```text
config/
├── qa.properties
├── staging.properties
└── prod.properties
```

Example:

```properties
base.url=https://api.example.com
request.timeout.ms=15000
retry.count=2

# Report branding + behavior (see 11. Reporting)
report.title=My API Automation Report
report.name=My API Automation Framework
report.overwrite=true
```

Run against an environment:

```bash
mvn test -Denv=qa
```

```bash
mvn test -Denv=staging
```

Do not hardcode environment URLs in tests.

---

# 13. Secrets

Never commit real credentials.

Use:

```text
secrets/secrets.properties
```

and keep only:

```text
secrets.properties.example
```

in Git.

Secrets can be supplied through environment variables or JVM properties.

Sensitive values are also redacted from logs/reports.

---

# 14. Running Tests

### All tests

```bash
mvn test
```

### Specific class

```bash
mvn test -Dtest=UserTests
```

### Specific method

```bash
mvn test -Dtest=UserTests#createUser
```

### TestNG group

```bash
mvn test -Dgroups=smoke
```

### Environment

```bash
mvn test -Denv=staging
```

### Parallel execution

```bash
mvn test -Dparallel=classes -DthreadCount=4
```

---

# 15. Recommended Test Structure

Keep each test focused:

```text
Arrange
  ↓
Prepare test data
  ↓
Act
  ↓
Call API
  ↓
Assert
  ↓
Validate response
```

Example:

```java
@Test
public void getUser_returnsActiveUser() {

    ApiResponse response =
            userService.get(userId);

    response
            .verifyStatusCode(200)
            .verifyField("status", "ACTIVE");
}
```

---

# 16. Best Practices

### Do

- Keep tests short and readable
- Keep test data external
- Reuse service methods
- Use meaningful assertions
- Keep credentials outside Git
- Design tests for parallel execution
- Use schema validation where useful
- Keep application-specific code under `src/test`

### Avoid

- Hardcoding credentials
- Hardcoding environment URLs
- Repeating authentication logic
- Putting raw Rest Assured setup in every test
- Storing shared test state in static variables
- Adding unnecessary abstraction

---

# 17. Adding a Test — Quick Checklist

- [ ] Identify the API and expected behavior
- [ ] Check whether a service method already exists
- [ ] Add test data if required
- [ ] Add a service method if required
- [ ] Create the TestNG test
- [ ] Add assertions
- [ ] Run the test
- [ ] Check the HTML report

---

## Final Principle

A tester should be able to start with:

```text
Test Data
   +
Service
   +
TestNG Test
   +
Assertions
```

and let the framework handle:

```text
HTTP execution
Authentication
Configuration
Test data loading
API chaining
Logging
Reporting
Parallel execution
```

**Write the test. Let the framework handle the plumbing.**
