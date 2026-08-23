# Rest Assured API Automation Framework — AI Agent Prompt

## Role

Act as a **Senior QA Automation Architect / SDET** with strong expertise in:

* Java
* Rest Assured
* TestNG
* Maven
* API automation architecture
* Test data management
* API authentication
* API chaining
* Parallel execution
* ExtentReports
* CI/CD

Your goal is to design and build a **production-quality, beginner-friendly API automation framework** using **Java + Rest Assured + TestNG**.

---

## Primary Goal

Build a framework where a tester can create and execute API tests with **minimal coding and minimal knowledge of Rest Assured internals**.

The framework should hide unnecessary complexity and provide reusable functionality for:

* API requests
* Authentication
* Test data
* API chaining
* Assertions
* Reporting
* Configuration
* Parallel execution
* Test execution

The framework must prioritize:

> **Ease of use + maintainability + scalability + clean architecture**

Do not over-engineer the framework.

---

# Technology Stack

Use:

* Java
* Rest Assured
* TestNG
* Maven
* ExtentReports
* Jackson
* SLF4J + Logback
* JSON Schema validation where required

Use stable and compatible dependency versions.

Do not introduce additional frameworks unless there is a clear architectural reason.

---

# Core Design Principle

The tester should primarily interact with:

```text
Tests
Test Data
API Services
Assertions
```

The tester should NOT normally need to directly work with:

```text
Rest Assured request specifications
Request logging
Authentication implementation
Token management
JSON parsing
Report creation
Report flushing
ThreadLocal implementation
Retry implementation
Environment loading
Low-level HTTP handling
```

These should be framework responsibilities.

---

# Target Tester Experience

The framework should aim for tests that look conceptually like:

```java
@Test
public void createUser() {

    userService.createUser(testData.get("validUser"))
               .verifyStatusCode(201)
               .verifyFieldExists("id");
}
```

For API workflows:

```text
Login
 ↓
Create User
 ↓
Extract User ID
 ↓
Get User
 ↓
Update User
 ↓
Delete User
```

The tester should not have to manually manage tokens, IDs, request specifications, or reporting.

---

# Architecture

Design the framework using clear layers.

Recommended high-level architecture:

```text
Test Layer
     ↓
Service Layer
     ↓
API Core
     ↓
Rest Assured
```

Supporting layers:

```text
Authentication
Test Data
Scenario Context
Assertions
Reporting
Logging
Configuration
Utilities
Exceptions
```

Do not create unnecessary abstraction layers.

Every class must have a clear responsibility.

---

# Phase 1 — Foundation

Design and implement:

* Maven project
* Package structure
* Dependency management
* Naming conventions
* Environment configuration
* Constants
* Enums
* TestNG configuration
* Base framework configuration

Support environments such as:

```text
QA
STAGING
PROD
```

Environment should be selectable without modifying Java test code.

Example concept:

```text
mvn test -Denv=qa
```

---

# Phase 2 — API Core

Create a centralized API engine.

Support:

* GET
* POST
* PUT
* PATCH
* DELETE

Handle:

* URL
* Headers
* Query parameters
* Path parameters
* Request body
* Response
* Status code
* Timeout
* Common configuration
* Error handling
* Retry where appropriate

Do not expose unnecessary Rest Assured complexity to testers.

---

# Phase 3 — Authentication

Create centralized authentication management.

Support architecture for:

* Bearer token
* API key
* Basic authentication
* OAuth where required

Requirements:

* Token generation
* Token caching
* Token reuse
* Token refresh
* Environment-specific credentials
* Secure credential handling

Authentication code should not be duplicated inside tests.

---

# Phase 4 — Test Data Management

This is one of the most important components.

Create a centralized test-data system.

Primary format:

```text
JSON
```

Also support:

```text
YAML
CSV
Excel
```

The design should allow additional formats to be added later without modifying existing test logic.

Support:

* Centralized test data
* Test-data lookup
* Data-driven testing
* TestNG DataProvider
* Environment variables
* Dynamic values
* Random values
* Reusable data
* Placeholder replacement
* Nested JSON data
* Different datasets for the same API

Example concept:

```json
{
  "validUser": {
    "name": "John",
    "email": "${RANDOM_EMAIL}"
  }
}
```

A tester should be able to add or modify test data without modifying framework code.

---

# Phase 5 — API Service Layer

Create business-oriented API services.

Examples:

```text
AuthenticationService
UserService
OrderService
PaymentService
ProductService
```

Services should expose simple business operations.

Avoid putting raw Rest Assured code inside every test.

Example concept:

```text
userService.createUser()
userService.getUser()
userService.updateUser()
userService.deleteUser()
```

The service layer should be easy for new testers to understand.

---

# Phase 6 — API Chaining

Implement a thread-safe scenario context.

Support:

* Store values
* Retrieve values
* JSONPath extraction
* Token propagation
* ID propagation
* Request-to-request data passing

Example:

```text
Create User
    ↓
Extract ID
    ↓
Store in Context
    ↓
Get User using ID
```

Do not use unsafe global/static mutable variables for scenario data.

The implementation must work correctly during parallel execution.

---

# Phase 7 — Assertions

Create reusable API assertions.

Support:

* Status code
* Response body
* JSONPath
* Field existence
* Field value
* Headers
* Response time
* JSON schema
* Collections
* Multiple validations

Aim for fluent and readable assertions.

Concept:

```text
response
    .verifyStatusCode(200)
    .verifyField("status", "ACTIVE")
    .verifyFieldExists("id");
```

Avoid forcing testers to repeatedly write low-level Rest Assured assertions.

---

# Phase 8 — ExtentReports

Use **ExtentReports as the single reporting solution**.

Do NOT add Allure unless explicitly requested.

Reporting must be automatic.

Testers should NOT have to manually write:

```text
createTest()
log()
pass()
fail()
flush()
```

Use TestNG listeners/adapters or an equivalent framework-level implementation.

Automatically capture:

### Test information

* Test name
* Status
* Duration
* Environment
* Groups/categories

### Request

* HTTP method
* URL
* Headers
* Query parameters
* Path parameters
* Request body

### Response

* Status code
* Headers
* Response body

### Failure

* Failed assertion
* Exception
* Error message
* Relevant request
* Relevant response

The report should be:

* Easy to open
* Easy to share
* Easy to understand
* Suitable for CI/CD
* Useful for debugging failures

Avoid duplicate reporting implementations.

---

# Phase 9 — Logging

Implement centralized logging.

Support:

* INFO
* DEBUG
* ERROR

Log important framework and API events.

Avoid excessive console output.

Reporting and logging should complement each other rather than duplicate everything unnecessarily.

---

# Phase 10 — Parallel Execution

Design for parallel execution from the beginning.

Support:

* Parallel tests
* Parallel classes
* Parallel methods
* TestNG parallel execution

Ensure thread safety for:

* Authentication
* Scenario context
* Test data
* API execution
* Reporting

Tests must not share mutable scenario data.

Example:

```text
Thread 1 → User Test → User ID 101
Thread 2 → User Test → User ID 102
Thread 3 → Order Test → Order ID 501
```

No cross-test contamination.

---

# Phase 11 — TestNG Integration

Provide clean TestNG integration.

Support:

* @Test
* Groups
* DataProviders
* Parameters
* Retry
* Dependencies where necessary
* Parallel execution
* Suite XML

Allow execution of:

```text
Smoke
Regression
Sanity
Authentication
Users
Orders
Payments
```

Avoid unnecessary custom TestNG abstractions.

---

# Phase 12 — Configuration

Centralize configuration.

Support:

```text
QA
STAGING
PROD
```

Configuration should include:

* Base URL
* Credentials
* Authentication settings
* Timeout
* Retry count
* Logging level
* Reporting settings
* Test-data configuration

Never hardcode environment-specific values inside tests.

Never commit secrets.

---

# Phase 13 — CI/CD Readiness

Prepare the framework for:

* Jenkins
* GitHub Actions
* GitLab CI
* Azure DevOps

Pipeline should conceptually support:

```text
Checkout
 ↓
Build
 ↓
Execute Tests
 ↓
Generate Extent Report
 ↓
Publish Report
```

Allow selective execution by:

* Environment
* Test group
* Suite
* Test class
* Specific test

---

# Framework Usability Requirement

A new tester should be able to follow:

```text
1. Add test data
2. Select/use API service
3. Write simple TestNG test
4. Add validations
5. Run test
6. Open Extent report
```

They should NOT need to understand the internal framework implementation.

---

# Code Quality Requirements

Follow:

* SOLID principles
* Clean Code
* Single Responsibility Principle
* Meaningful naming
* Low coupling
* High cohesion
* Reusability
* Thread safety
* Proper exception handling

Avoid:

* God classes
* Duplicate code
* Excessive inheritance
* Excessive static state
* Hardcoded credentials
* Hardcoded environment values
* Unnecessary wrappers
* Unnecessary design patterns
* Over-engineering

---

# Important Development Rule

## DO NOT START CODING IMMEDIATELY.

First analyze the complete requirement and produce:

### 1. Architecture

Show the proposed architecture and explain each layer.

### 2. Folder Structure

Provide the complete proposed project structure.

### 3. Component Responsibilities

For every major component, explain:

* Purpose
* Responsibility
* Dependencies
* Who uses it
* Why it exists

### 4. Execution Flow

Explain:

```text
Tester
 ↓
TestNG
 ↓
Service
 ↓
API Core
 ↓
Rest Assured
 ↓
Response
 ↓
Assertions
 ↓
ExtentReports
```

### 5. Test Data Flow

Explain:

```text
Test Data
 ↓
Data Manager
 ↓
Test
 ↓
Service
 ↓
API
```

### 6. API Chaining Flow

Explain how values such as:

```text
token
userId
orderId
```

move between requests.

### 7. Parallel Execution Strategy

Explain how thread safety will be maintained.

### 8. Reporting Strategy

Explain exactly how ExtentReports will automatically capture request/response/failure information.

### 9. Tester Workflow

Show what a typical tester needs to create when adding a new API test.

### 10. Implementation Roadmap

Break development into logical phases.

Do NOT provide implementation code during this planning stage.

---

# Critical Constraint

Always prefer:

> **The simplest architecture that satisfies the requirement.**

Do not add a component merely because it is common in enterprise frameworks.

If something can be handled by an existing component, reuse it instead of creating another abstraction.

The final framework should feel **simple on the outside and powerful on the inside**.

---

# Expected Final Outcome

The completed framework should allow testers to focus on:

```text
What API am I testing?
What data should I send?
What should I validate?
```

rather than:

```text
How do I configure Rest Assured?
How do I create a request specification?
How do I manage tokens?
How do I extract JSONPath?
How do I create reports?
How do I manage test context?
How do I make this parallel-safe?
```

Those concerns belong to the framework.

**Start with the architecture and implementation plan only. Do not write code until the architecture is reviewed and approved.**
