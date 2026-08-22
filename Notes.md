# Rest Assured — Complete Notes

*A beginner-friendly, hands-on guide to testing REST APIs in Java with Rest Assured + TestNG.*

## Before You Start

**What you should already know:** basic Java (classes, methods, imports) and how to run a Maven
project (`mvn test`). You do **not** need any prior API-testing experience — every REST/HTTP/JSON
term used below is explained the first time it shows up, and there's a [Glossary](#glossary) at
the very end for quick lookups.

**What this repo actually has right now:** just `pom.xml`, `README.md`, and this file — no `src`
folder yet. [§17 Project Structure to Create](#17-project-structure-to-create) shows exactly what
to add.

**How to read these notes:**
- **Part 1–2** build the mental model — what Rest Assured is, and how a request/response actually
  works. Mostly reading, a little code.
- **Part 3–4** are hands-on: copy-pasteable, runnable TestNG tests against free public APIs
  (`jsonplaceholder.typicode.com`, `httpbin.org`) — no real backend or API key needed, so you can
  run every example in this file as-is.

If a term feels unfamiliar the first time you read it, keep going — it's almost always explained
either right there or a few lines later.

---

## Table of Contents

**Part 1 — Fundamentals**
1. [What is Rest Assured?](#1-what-is-rest-assured)
2. [Why Use It?](#2-why-use-it)
3. [Key Features](#3-key-features)
4. [DSL Syntax & Request Flow](#4-dsl-syntax--request-flow)
5. [RequestSpecification](#5-requestspecification)
6. [HTTP Methods](#6-http-methods)
7. [Request Parameters](#7-request-parameters)
8. [Request Headers](#8-request-headers)
9. [Request Body](#9-request-body)

**Part 2 — Requests & Responses**

10. [The Response Object](#10-the-response-object)
11. [JSONPath](#11-jsonpath)
12. [Advantages](#12-advantages)
13. [Disadvantages](#13-disadvantages)
14. [Mental Model](#14-mental-model)
15. [Quick Revision (Parts 1 & 2)](#15-quick-revision)

**Part 3 — Response Validation & Extraction**

16. [Project Setup](#16-project-setup)
17. [Project Structure to Create](#17-project-structure-to-create)
18. [Sample CRUD Test Class — Beginner Version (Plain JSON, No POJO)](#18-sample-crud-test-class--beginner-version-plain-json-no-pojo)
19. [Sample CRUD Test Class — Leveling Up with a POJO](#19-sample-crud-test-class--leveling-up-with-a-pojo)
20. [Running the Tests](#20-running-the-tests)
21. [POJOs Used Below](#21-pojos-used-below)
22. [Status Code & Status Line Validation](#22-status-code--status-line-validation)
23. [Response Header Validation](#23-response-header-validation)
24. [Hamcrest Matchers — Assertion Building Blocks](#24-hamcrest-matchers--assertion-building-blocks)
25. [Response Body Validation](#25-response-body-validation)
26. [JSONPath — Nested Objects & Arrays](#26-jsonpath--nested-objects--arrays)
27. [Extracting Data from Arrays](#27-extracting-data-from-arrays)
28. [Combining Multiple Assertions](#28-combining-multiple-assertions)
29. [Validation vs Extraction, `extract()`](#29-validation-vs-extraction-extract)
30. [Extracting Headers & Cookies](#30-extracting-headers--cookies)
31. [Response Time & Content-Type Validation](#31-response-time--content-type-validation)
32. [Response as String & Pretty Print](#32-response-as-string--pretty-print)
33. [Collection Size / Contents / Negative Validation](#33-collection-size--contents--negative-validation)
34. [Complete Validation Example](#34-complete-validation-example)

**Part 4 — Advanced Rest Assured**

35. [Authentication (Basic, Preemptive, Bearer/OAuth2)](#35-authentication-basic-preemptive-beareroauth2)
36. [Serialization (Object → JSON)](#36-serialization-object--json)
37. [Deserialization (JSON → Object)](#37-deserialization-json--object)
38. [Deserializing JSON Arrays into `List<T>`](#38-deserializing-json-arrays-into-listt)
39. [Advanced JSONPath — Filtering](#39-advanced-jsonpath--filtering)
40. [PUT & DELETE Requests](#40-put--delete-requests)
41. [POST → Serialize → Send → Deserialize (Full Round Trip)](#41-post--serialize--send--deserialize-full-round-trip)
42. [Full Runnable Test Class](#42-full-runnable-test-class)

**Appendix**

- [Glossary](#glossary)

---

## 1. What is Rest Assured?

Rest Assured is an **open-source Java library** for testing and validating REST APIs — the
back-end endpoints that return data (usually JSON) instead of a rendered web page. It's a
**headless client**: it sends real HTTP requests and reads real HTTP responses entirely in code,
with no browser or GUI involved. Think of it as the code equivalent of a tool like Postman, except
it lives inside your Java test suite so API checks run automatically alongside the rest of your
automated tests.

> In one line: **Rest Assured automates REST API testing using Java.**

It supports every common HTTP method — `GET`, `POST`, `PUT`, `DELETE`, `PATCH`, `OPTIONS`, `HEAD`
— and can validate every part of a response: status code, headers, cookies, and body content, in
both JSON and XML.

---

## 2. Why Use It?

Compared to sending requests with a raw HTTP client and hand-parsing the response yourself, Rest
Assured removes most of the boilerplate:

- **Open source** — free, active community
- **Simplifies testing** — easier than raw HTTP clients
- **Java-native** — fits Java-based test automation
- **Built-in validation** for API responses
- **Multi-method support** (GET/POST/PUT/DELETE/etc.)

---

## 3. Key Features

A quick reference of what Rest Assured gives you out of the box:

| Feature | Description |
|---|---|
| REST testing | Core purpose |
| JSON/XML support | Test both formats |
| JSONPath / XMLPath | Locate specific data, e.g. `$['store']['book'][3]['title']` |
| Request validation | Params, headers, cookies, content |
| Response validation | Validate HTTP responses |
| Spec reuse | Reusable request/response specs |
| File upload | Multipart upload support |

---

## 4. DSL Syntax & Request Flow

**DSL** stands for **Domain-Specific Language** — a small, focused vocabulary built for one job
(here: describing HTTP requests and responses) instead of general-purpose code. Rest Assured's DSL
reads almost like an English sentence, in the same `given/when/then` style used by BDD
(Behavior-Driven Development) tools like Cucumber:

```java
given()
    .when()
    .then();
```

- **given()** → Define request details (what to send)
- **when()** → Perform the request (action to take)
- **then()** → Validate the response (what to check)

**Overall flow:**

```text
Create Request
      ↓
Configure Request
      ↓
Send HTTP Request
      ↓
Receive Response
      ↓
Validate Response
```

---

## 5. RequestSpecification

Every Rest Assured test starts by describing the request you want to send — that description is
called a `RequestSpecification`, and you build it up inside `given()`. It can contain:

- Base URI
- Headers
- Parameters
- Cookies
- Authentication
- Request body
- Content type

Example:

```java
given()
    .header("Accept", "application/json")
    .queryParam("page", 1)
```

---

## 6. HTTP Methods

If you're new to REST APIs: an API exposes URLs called **endpoints**, and you interact with the
same endpoint differently depending on which HTTP method you send — the method tells the server
*what you intend to do* to that resource.

| Method  | Purpose                       |
| ------- | ------------------------------ |
| GET     | Retrieve data                 |
| POST    | Create data                   |
| PUT     | Update/replace data           |
| PATCH   | Partially update data         |
| DELETE  | Delete data                   |
| HEAD    | Retrieve headers              |
| OPTIONS | Retrieve supported operations |

Basic examples (just showing the syntax — these don't specify a `baseUri` yet, so they won't run
standalone; fully runnable versions with a real host start in Part 3):

```java
given().when().get("/users");
given().when().post("/users");
given().when().put("/users/1");
given().when().patch("/users/1");
given().when().delete("/users/1");
```

---

## 7. Request Parameters

**Query Parameters** — appended to the URL after a `?`, typically used for filtering, sorting, or
pagination:

```text
/users?page=2
```
```java
.queryParam("page", 2)
```

**Path Parameters** — embedded directly in the URL path, typically used to identify *which*
resource you mean (e.g. which user):

```text
/users/123
```
```java
.pathParam("id", 123)
```

**Form Parameters** — used when sending form-encoded data (like an HTML form submission), as
opposed to a JSON body.

---

## 8. Request Headers

Headers are extra metadata sent alongside a request — they describe the request without being
part of its actual content. Common examples:

```text
Content-Type    — what format the request body is in (e.g. application/json)
Accept          — what format you want the response in
Authorization   — credentials/tokens for authenticating the request
```

Rest Assured lets you add headers individually or several at once:

```java
.header("Accept", "application/json")
```

---

## 9. Request Body

For methods such as POST, PUT, and PATCH, you usually need to send data along with the request —
that data is the **request body**. Most REST APIs speak **JSON** (JavaScript Object Notation): a
lightweight text format for structured data, written as key–value pairs, optionally nested inside
objects (`{ }`) and arrays (`[ ]`).

Example request body:

```json
{
  "name": "John",
  "email": "john@test.com"
}
```

---

## 10. The Response Object

After sending a request, Rest Assured hands you back a `Response` object containing:

- Status code
- Status line
- Headers
- Cookies
- Response body
- Response time

Example:

```java
Response response =
    given()
    .when()
    .get("/users");
```

**Reading the response:**

```text
Response
   ├── Status
   ├── Headers
   ├── Cookies
   └── Body
```

The response body can be read as a plain String, or parsed as structured JSON/XML — which is
exactly what JSONPath (next section) is for.

---

## 11. JSONPath

For JSON responses, Rest Assured provides **JSONPath** — a query language for picking a specific
value out of a JSON document by describing *where* it lives, instead of manually digging through
nested maps and lists yourself.

Given this JSON:

```json
{
  "id": 101,
  "name": "John"
}
```

The *formal* JSONPath syntax to reach `id` is `$.id` or `$['id']` (the `$` means "the whole
document"). Rest Assured also accepts a shorter, simplified path when you use it inside `.body()`
or `.path()` — you'll see both styles throughout this file:

| You want | Simplified path (used in `.body("...")`) | Formal JSONPath |
|---|---|---|
| Top-level field | `"id"` | `$.id` |
| Nested field | `"address.city"` | `$.address.city` |
| Array element by index | `"[0].userId"` | `$[0].userId` |
| Every value of a field across an array | `"title"` (with `getList`) | `$..title` |

JSONPath becomes especially useful once JSON gets deeply nested or contains arrays — e.g. reaching
a book's title inside a store's inventory: `$['store']['book'][3]['title']`. §26 and §27 put this
into practice against a real API.

---

## 12. Advantages

- Open source
- Easy setup
- Rich, readable syntax
- Built-in assertions
- Less code than raw HTTP clients
- Easy JSON/XML parsing
- Headers/cookies support
- Response-time validation
- Logging support
- Authentication support
- JSONPath/XMLPath navigation
- JSON Schema validation
- Multipart data support
- Integrates with other Java tools (JUnit, TestNG, etc.)

---

## 13. Disadvantages

- **No SOAP support** — REST only
- **Requires Java knowledge**
- **No built-in reporting**

---

## 14. Mental Model

```text
             REST ASSURED
                  │
        ┌─────────┴─────────┐
        ↓                   ↓
     REQUEST              RESPONSE
   GET/POST/etc.        Status Code
   Headers              Headers
   Parameters           Body
   Cookies              JSON/XML
   Body                 Validation
        └─────────┬─────────┘
                  ↓
             TEST RESULT
```

---

## 15. Quick Revision

```text
RestAssured
     ↓
given()
     ↓
RequestSpecification
     ↓
HTTP Method
     ↓
Request
     ↓
Response
     ↓
JSONPath / Response Data
```

**Key topics to remember:**
RequestSpecification · HTTP methods · Query parameters · Path parameters · Headers · Request body · Response object · Response data · JSONPath

**Core takeaway:**

> Rest Assured lets you **build a request, send it to the API, receive the response, and access/validate the response data** — all in readable, BDD-style Java code.

If any of this still feels abstract, that's expected — it'll click once you run real code, starting
right now in Part 3.

---

## 16. Project Setup

`pom.xml` dependencies (this matches what's actually in this repo's `pom.xml`, Java 21 + Maven):

```xml
<dependencies>
    <!-- Source: https://mvnrepository.com/artifact/io.rest-assured/rest-assured -->
    <dependency>
        <groupId>io.rest-assured</groupId>
        <artifactId>rest-assured</artifactId>
        <version>5.5.6</version>
    </dependency>
    <!-- Source: https://mvnrepository.com/artifact/org.testng/testng -->
    <dependency>
        <groupId>org.testng</groupId>
        <artifactId>testng</artifactId>
        <version>7.11.0</version>
        <scope>test</scope>
    </dependency>
    <!-- Required for POJO serialization/deserialization (.body(pojo), .extract().as(Class)) -->
    <!-- Source: https://mvnrepository.com/artifact/com.fasterxml.jackson.core/jackson-databind -->
    <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
        <version>2.18.2</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Note: there's no separate Hamcrest dependency here — `rest-assured` already pulls Hamcrest in
**transitively** (as a dependency of a dependency), so `org.hamcrest.Matchers.*` is available for
free the moment `rest-assured` is on the classpath. **Jackson is different** — `rest-assured` does
**not** pull in a JSON mapper transitively, so it must be added explicitly.

> **When you actually need Jackson:** only when a POJO crosses the JSON boundary — passing an
> object straight to `.body(somePojo)` (serialization, §36) or calling `.extract().as(SomeClass.class)`
> (deserialization, §37–§38). Tests that only assert on JSONPath strings (`.body("id", equalTo(1))`)
> never touch a POJO and would run fine without it. Skipping this dependency is exactly what causes:
> ```text
> java.lang.IllegalStateException: Cannot serialize object because no JSON serializer found in
> classpath. Please put Jackson (Databind), Gson, Johnzon, or Yasson in the classpath.
> ```
> — e.g. in [§19's](#19-sample-crud-test-class--leveling-up-with-a-pojo) `createPost`/`updatePost`, which both call
> `.body(post)` with a `Post` object.

Static imports used throughout this file (add these to the top of any test class you write):

```java
import static io.restassured.RestAssured.*;
import static org.hamcrest.Matchers.*;
```

A **static import** lets you call `given()` instead of `RestAssured.given()`, and `equalTo(...)`
instead of `Matchers.equalTo(...)` — purely a readability shortcut, nothing more.

---

## 17. Project Structure to Create

This repo currently only has `pom.xml` — there's no `src` folder yet. Since dependencies are
already configured (§16), the fastest path to a working, runnable test suite is to create the
folders below. We'll build the same four CRUD tests **twice**, in two stages:

1. **§18 — plain JSON strings, no POJO.** Start here. Nothing new to learn beyond what §22–§27
   already cover (JSONPath + Hamcrest matchers).
2. **§19 — the same tests, rewritten using the `Post` POJO.** Once stage 1 feels comfortable,
   this shows *why* POJOs are worth the extra class (needs the Jackson dependency from §16).

```text
src
└── test
    └── java
        ├── models
        │   └── Post.java               # POJO — only used by the §19 "leveling up" version
        └── tests
            ├── CrudTestsBeginner.java   # §18 — start here (plain JSON, no POJO)
            └── CrudTests.java          # §19 — same 4 tests, rewritten with the POJO
```

```bash
mkdir -p src/test/java/models src/test/java/tests
```

`Post.java` (only needed once you get to §19 — same shape used throughout this file, maps `https://jsonplaceholder.typicode.com/posts/{id}`):

```java
package models;

public class Post {
    private int userId;
    private int id;
    private String title;
    private String body;

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
}
```

---

## 18. Sample CRUD Test Class — Beginner Version (Plain JSON, No POJO)

One TestNG class covering **Create (POST)**, **Read (GET)**, **Update (PUT)**, and **Delete (DELETE)**
against the public `jsonplaceholder.typicode.com` API — no auth needed, safe to run repeatedly since
it's a fake/mock REST API that just echoes back what you send.

This version deliberately **skips POJOs**: request bodies are plain JSON strings, and every check
is a JSONPath body assertion (the same style already used in §22–§27). No `models` package, no
Jackson dependency, nothing to import beyond what §16 already sets up — the smallest possible
working CRUD suite.

`src/test/java/tests/CrudTestsBeginner.java`:

```java
package tests;

import io.restassured.http.ContentType;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class CrudTestsBeginner {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- CREATE (POST) ----------
    @Test
    public void createPost() {
        String requestBody =
            "{ \"userId\": 10, \"title\": \"Learning Rest Assured CRUD\", " +
            "\"body\": \"This post is created via a POST request.\" }";

        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .post("/posts")
        .then()
            .statusCode(201)
            .body("title", equalTo("Learning Rest Assured CRUD"))
            .body("userId", equalTo(10));
    }

    // ---------- READ (GET) ----------
    @Test
    public void readPost() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .statusCode(200)
            .body("id", equalTo(1))
            .body("userId", equalTo(1))
            .body("title", not(emptyString()));
    }

    // ---------- UPDATE (PUT) ----------
    @Test
    public void updatePost() {
        String requestBody =
            "{ \"userId\": 1, \"title\": \"Updated Title via PUT\", " +
            "\"body\": \"Updated body content.\" }";

        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body(requestBody)
        .when()
            .put("/posts/1")
        .then()
            .statusCode(200)
            .body("title", equalTo("Updated Title via PUT"));
    }

    // ---------- DELETE ----------
    @Test
    public void deletePost() {
        given()
            .baseUri(BASE_URI)
        .when()
            .delete("/posts/1")
        .then()
            .statusCode(200); // jsonplaceholder returns 200 with an empty {} body
    }
}
```

**The catch:** hand-writing JSON as an escaped Java string works fine for a tiny body like this,
but it gets ugly and error-prone fast — miscounted quotes, no compiler help if a field name is
wrong, and no easy way to reuse the same object for both the request and a later assertion. That's
the exact problem §19 solves next.

---

## 19. Sample CRUD Test Class — Leveling Up with a POJO

Same four operations as §18, rewritten to send and receive a real `Post` object (§21) instead of a
raw JSON string. Rest Assured serializes the object for you when it's passed to `.body(...)` (§36)
and can deserialize the response straight back into one via `.extract().as(Post.class)` (§37). The
trade-off: this needs the Jackson dependency from §16, since object ⇄ JSON conversion doesn't work
without a JSON mapper on the classpath.

`src/test/java/tests/CrudTests.java`:

```java
package tests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import models.Post;
import org.testng.annotations.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.testng.Assert.assertEquals;

public class CrudTests {

    private static final String BASE_URI = "https://jsonplaceholder.typicode.com";

    // ---------- CREATE (POST) ----------
    @Test
    public void createPost() {
        Post newPost = new Post();
        newPost.setUserId(10);
        newPost.setTitle("Learning Rest Assured CRUD");
        newPost.setBody("This post is created via a POST request.");

        Post created =
            given()
                .baseUri(BASE_URI)
                .contentType(ContentType.JSON)
                .body(newPost)
            .when()
                .post("/posts")
            .then()
                .statusCode(201)
                .body("title", equalTo(newPost.getTitle()))
                .extract()
                .as(Post.class);

        assertEquals(created.getTitle(), newPost.getTitle());
        System.out.println("Created post id: " + created.getId());
    }

    // ---------- READ (GET) ----------
    @Test
    public void readPost() {
        given()
            .baseUri(BASE_URI)
        .when()
            .get("/posts/1")
        .then()
            .statusCode(200)
            .body("id", equalTo(1))
            .body("userId", equalTo(1))
            .body("title", not(emptyString()));
    }

    // ---------- UPDATE (PUT) ----------
    @Test
    public void updatePost() {
        Post updatedPost = new Post();
        updatedPost.setUserId(1);
        updatedPost.setTitle("Updated Title via PUT");
        updatedPost.setBody("Updated body content.");

        given()
            .baseUri(BASE_URI)
            .contentType(ContentType.JSON)
            .body(updatedPost)
        .when()
            .put("/posts/1")
        .then()
            .statusCode(200)
            .body("title", equalTo("Updated Title via PUT"));
    }

    // ---------- DELETE ----------
    @Test
    public void deletePost() {
        given()
            .baseUri(BASE_URI)
        .when()
            .delete("/posts/1")
        .then()
            .statusCode(200); // jsonplaceholder returns 200 with an empty {} body
    }
}
```

---

## 20. Running the Tests

**Option A — Maven CLI:**

```bash
mvn test
```

This picks up any class ending in `*Test`/`*Tests` (or annotated with `@Test`) via the Maven
Surefire plugin's TestNG support — no extra config needed for a quick run, but adding a
`testng.xml` (below) gives explicit control over which suites/tests run.

**Option B — `testng.xml` suite file** (place at the project root, covers both §18 and §19 classes):

```xml
<!DOCTYPE suite SYSTEM "https://testng.org/testng-1.0.dtd">
<suite name="CrudSuite">
    <test name="CrudTestsBeginner">
        <classes>
            <class name="tests.CrudTestsBeginner"/>
        </classes>
    </test>
    <test name="CrudTests">
        <classes>
            <class name="tests.CrudTests"/>
        </classes>
    </test>
</suite>
```

Run it with:

```bash
mvn test -DsuiteXmlFile=testng.xml
```

**Option C — IDE:** right-click either `CrudTestsBeginner.java` or `CrudTests.java` → **Run** (IntelliJ
auto-detects the TestNG annotations once the `testng` dependency in `pom.xml` is resolved).

**Quick sanity check:** all four tests in each class should pass independently — `jsonplaceholder`
is a mock API, so `createPost` doesn't persist a real row, and `deletePost` doesn't actually remove
`/posts/1` for anyone else. That's what makes it safe for practicing full CRUD flows repeatedly,
in either version.

---

## 21. POJOs Used Below

A **POJO** (Plain Old Java Object) is just a class with private fields plus public getters/setters —
no special base class, no framework annotations required. Rest Assured uses one of two JSON
libraries under the hood (Jackson or Gson, whichever is on the classpath) to convert between JSON
and POJOs automatically:

- **Serialization** (Java → JSON): pass a POJO instance to `.body(someObject)` on a request, and it
  gets turned into a JSON request body — see [§36 Serialization](#36-serialization-object--json).
- **Deserialization** (JSON → Java): call `.extract().as(SomeClass.class)` on a response, and the
  JSON gets turned back into a POJO you can call getters on — see
  [§37 Deserialization](#37-deserialization-json--object) and
  [§38 Deserializing JSON Arrays into `List<T>`](#38-deserializing-json-arrays-into-listt).

The mapping is done **by field name**: each JSON key must match a field name in the class (getter/setter
included) for the value to land in the right place. A field with no matching JSON key is simply left
at its default (`0`, `null`, etc.); a JSON key with no matching field is ignored.

The four classes below are the POJOs referenced throughout the rest of this file (Parts 3 & 4), and
they mirror two real endpoints from `jsonplaceholder.typicode.com`:

| Class | Maps to | Notes |
|---|---|---|
| `Post` | `GET/POST /posts/{id}` | Flat — 4 primitive/String fields, no nesting. Used directly in [§19 Sample CRUD Test Class — Leveling Up with a POJO](#19-sample-crud-test-class--leveling-up-with-a-pojo) and the serialization/deserialization examples. |
| `User` | `GET /users/{id}` | The top-level object for a user; has a nested `Address` and a nested `Company`. |
| `Address` | `User.address` | Nested inside `User`; itself has a nested `Geo` object — demonstrates a **two-level-deep** nested POJO. |
| `Geo` | `User.address.geo` | The innermost object (`lat`/`lng` coordinates) — only reachable via `user.getAddress().getGeo()`. |
| `Company` | `User.company` | A second, sibling nested object inside `User` (alongside `Address`). |

So a single `User` object mirrors this JSON shape:

```text
User
├── id, name, username, email, phone, website
├── address: Address
│   ├── street, suite, city, zipcode
│   └── geo: Geo
│       └── lat, lng
└── company: Company
    └── name, catchPhrase, bs
```

```java
// Post.java  — maps https://jsonplaceholder.typicode.com/posts/{id}
public class Post {
    private int userId;
    private int id;
    private String title;
    private String body;

    // getters & setters
    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
}
```

```java
// Geo.java
public class Geo {
    private String lat;
    private String lng;
    public String getLat() { return lat; }
    public void setLat(String lat) { this.lat = lat; }
    public String getLng() { return lng; }
    public void setLng(String lng) { this.lng = lng; }
}
```

```java
// Address.java  — nested inside User, mirrors ToolsQA's user.address.city example
public class Address {
    private String street, suite, city, zipcode;
    private Geo geo;
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getSuite() { return suite; }
    public void setSuite(String suite) { this.suite = suite; }
    public String getZipcode() { return zipcode; }
    public void setZipcode(String zipcode) { this.zipcode = zipcode; }
    public Geo getGeo() { return geo; }
    public void setGeo(Geo geo) { this.geo = geo; }
}
```

```java
// Company.java
public class Company {
    private String name, catchPhrase, bs;
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCatchPhrase() { return catchPhrase; }
    public void setCatchPhrase(String catchPhrase) { this.catchPhrase = catchPhrase; }
    public String getBs() { return bs; }
    public void setBs(String bs) { this.bs = bs; }
}
```

```java
// User.java — maps https://jsonplaceholder.typicode.com/users/{id}
public class User {
    private int id;
    private String name, username, email, phone, website;
    private Address address;
    private Company company;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public Address getAddress() { return address; }
    public void setAddress(Address address) { this.address = address; }
    public Company getCompany() { return company; }
    public void setCompany(Company company) { this.company = company; }
}
```

---

## 22. Status Code & Status Line Validation

Every HTTP response starts with a **status code** — a 3-digit number the server uses to say what
happened (`200` = OK, `201` = Created, `404` = Not Found, `500` = Server Error, and so on). The
**status line** is the full first line of the raw response, e.g. `HTTP/1.1 200 OK`. Both are
checked inside `.then()`, which is where every validation in this file happens:

```java
@Test
public void statusCodeValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .statusCode(200);
}

@Test
public void statusLineValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .statusLine(containsString("200"));
}
```

`containsString("200")` is a **Hamcrest matcher** — a readable way of expressing "the status line
should contain the text 200" instead of a raw string comparison. §24 covers matchers properly;
for now, read `containsString(x)` as "must contain x somewhere".

---

## 23. Response Header Validation

Just like you can send headers on a request (§8), the server sends headers back on the response —
and you can assert on them the same way you assert on status codes:

```java
@Test
public void headerValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .header("Content-Type", containsString("application/json"));
}

@Test
public void multipleHeaderValidation() {
    given()
        .baseUri("https://httpbin.org")
    .when()
        .get("/response-headers?Cache-Control=no-cache&X-Custom-Header=RestAssured")
    .then()
        .statusCode(200)
        .header("Cache-Control", containsString("no-cache"))
        .header("X-Custom-Header", equalTo("RestAssured"));
}
```

`httpbin.org/response-headers` is a test endpoint that simply echoes back whatever headers you
pass it as query params — handy for practicing header assertions without needing a real API that
sets custom headers.

---

## 24. Hamcrest Matchers — Assertion Building Blocks

You've already seen `containsString(...)` and `equalTo(...)` used above — both are **Hamcrest
matchers**. Hamcrest is a small assertion library (bundled transitively with `rest-assured`, see
§16) that lets you describe *what a value should look like* in plain, readable English instead of
writing raw comparison logic yourself. Every `.body(path, matcher)` or `.header(name, matcher)` call
in this file takes a matcher as its second argument.

The matchers you'll run into throughout this file:

| Matcher | Meaning |
|---|---|
| `equalTo(x)` | value must equal `x` exactly |
| `not(matcher)` | value must **not** satisfy `matcher` |
| `emptyString()` | value must be `""` (used with `not(...)` to mean "must not be blank") |
| `containsString(x)` | value (a string) must contain `x` somewhere |
| `greaterThan(x)` / `lessThan(x)` | numeric comparison |
| `hasItem(x)` | a collection must contain `x` somewhere |
| `hasItems(x, y, ...)` | a collection must contain all of `x, y, ...` |
| `hasSize(n)` | a collection must have exactly `n` elements |
| `everyItem(matcher)` | every element in a collection must satisfy `matcher` |

```java
@Test
public void hamcrestMatchersDemo() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .body("userId", equalTo(1))                     // equalTo()
        .body("title", not(emptyString()))               // not()
        .body("id", greaterThan(0))                       // greaterThan()
        .body("id", lessThan(101));                        // lessThan()

    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts")
    .then()
        .body("userId", hasItem(1))                        // hasItem()
        .body("userId", hasItems(1, 2, 3));                 // hasItems()
}
```

---

## 25. Response Body Validation

`.body(jsonPath, matcher)` is how you assert on values inside the JSON response body — pick a
field by its (simplified) JSONPath (§11), then check it with a Hamcrest matcher (§24):

```java
@Test
public void bodyValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .body("userId", equalTo(1))
        .body("id", equalTo(1))
        .body("title", not(emptyString()));
}
```

---

## 26. JSONPath — Nested Objects & Arrays

Reaching a nested field is just dot notation (`parent.child`), and reaching an array element is
just a numeric index in brackets (`[n]`) — both are the simplified JSONPath style introduced in §11:

```java
@Test
public void nestedJsonPathValidation() {
    // GET /users/7 -> address.city = "Wisokyburgh"
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/users/7")
    .then()
        .statusCode(200)
        .body("address.city", equalTo("Wisokyburgh"))
        .body("company.name", not(emptyString()));
}

@Test
public void jsonArrayIndexValidation() {
    // GET /posts -> array of 100 posts
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts")
    .then()
        .statusCode(200)
        .body("[0].userId", equalTo(1))
        .body("[1].id", equalTo(2));
}
```

---

## 27. Extracting Data from Arrays

Sometimes you don't want to *assert* on a value — you want to pull it out and use it (print it,
loop over it, feed it into another request). That's **extraction**, not validation (§29 covers the
distinction properly). `response.jsonPath().getList(field, Type)` extracts every value of `field`
across a JSON array into a Java `List`:

```java
@Test
public void extractListOfValues() {
    Response response =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts");

    List<String> titles = response.jsonPath().getList("title", String.class);
    System.out.println("Total titles: " + titles.size());
    System.out.println("First title: " + titles.get(0));
}
```

---

## 28. Combining Multiple Assertions

Because `.then()` returns itself after each check, you can chain as many validations as you want
onto a single request/response — no need to repeat the request to check different things:

```java
@Test
public void combinedAssertions() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .statusCode(200)
        .contentType(ContentType.JSON)
        .body("userId", equalTo(1))
        .body("id", equalTo(1))
        .body("title", not(emptyString()));
}
```

---

## 29. Validation vs Extraction, `extract()`

Two different questions you can ask about the same response:

- **Validation** — *"Is this true about the response?"* (a pass/fail check, done inside `.then()`)
- **Extraction** — *"What is this value?"* (pulling data out to use it, via `.extract()`)

```java
@Test
public void validationVsExtraction() {
    // VALIDATION — "is the id 1?"
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .body("id", equalTo(1));

    // EXTRACTION — "what is the id?"
    int id =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts/1")
        .then()
            .extract()
            .path("id");

    System.out.println("Extracted id = " + id);

    String title =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts/1")
        .then()
            .extract()
            .path("title");

    System.out.println("Extracted title = " + title);
}
```

---

## 30. Extracting Headers & Cookies

Headers and cookies can be extracted the same way as body values. A **cookie** is a small piece of
data the server asks the client to store and send back on future requests (often used for sessions
or auth):

```java
@Test
public void extractHeader() {
    String contentType =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts/1")
        .then()
            .extract()
            .header("Content-Type");

    System.out.println("Content-Type header = " + contentType);
}

@Test
public void extractCookie() {
    // httpbin lets us set a cookie then read it back
    Response response =
        given()
            .baseUri("https://httpbin.org")
        .when()
            .get("/cookies/set?session=abc123");

    String session = response.getCookie("session");
    System.out.println("Extracted cookie 'session' = " + session);
}
```

---

## 31. Response Time & Content-Type Validation

Two more things worth checking beyond status/body: how long the request took, and what format the
response body actually is (`Content-Type`):

```java
@Test
public void responseTimeValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .time(lessThan(3000L)); // milliseconds — keep thresholds generous
}

@Test
public void contentTypeValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .contentType(ContentType.JSON);
}
```

---

## 32. Response as String & Pretty Print

When a test fails and you need to see exactly what the server sent back, these two are your
debugging tools — one gives you the raw body as text, the other prints it nicely formatted:

```java
@Test
public void responseAsStringAndPrettyPrint() {
    Response response =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts/1");

    String body = response.getBody().asString();
    System.out.println("Raw body: " + body);

    response.prettyPrint(); // formatted JSON to console — great for debugging
}
```

---

## 33. Collection Size / Contents / Negative Validation

Beyond checking individual fields, you can assert on an entire array's size or contents — and
**negative validation** means asserting something is *not* true (equally valid and often just as
important as asserting what *is* true):

```java
@Test
public void collectionSizeValidation() {
    // GET /posts?userId=1 -> exactly 10 posts belong to user 1
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts?userId=1")
    .then()
        .statusCode(200)
        .body("$", hasSize(10));
}

@Test
public void collectionContentsValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts?userId=1")
    .then()
        .body("id", hasItems(1, 2, 3));
}

@Test
public void negativeValidation() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/posts/1")
    .then()
        .body("title", not(equalTo("")))
        .body("userId", not(equalTo(999)));
}
```

`"$"` here means "the whole response body" — useful when the body itself is a JSON array (as
`/posts?userId=1` is), rather than an object with a named array field.

---

## 34. Complete Validation Example

Everything from §22–§33 combined into one realistic test — status, content type, a header, and
several body fields, including a nested one:

```java
@Test
public void completeValidationExample() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .get("/users/1")
    .then()
        .statusCode(200)
        .contentType(ContentType.JSON)
        .header("Content-Type", containsString("application/json"))
        .body("id", equalTo(1))
        .body("name", equalTo("Leanne Graham"))
        .body("email", containsString("@"))
        .body("address.city", not(emptyString()));
}
```

---

## 35. Authentication (Basic, Preemptive, Bearer/OAuth2)

Many real APIs require you to prove who you are before they'll respond. Three common styles, all
supported via `.auth()`:

- **Basic auth** — a username/password sent with each request. `.auth().basic(user, pass)`.
- **Preemptive basic auth** — same as above, but the credentials are sent on the *first* request
  instead of waiting for the server to challenge with a `401` first (some servers require this).
  `.auth().preemptive().basic(user, pass)`.
- **Bearer token / OAuth2** — a token (obtained separately, e.g. from a login endpoint) sent in the
  `Authorization: Bearer <token>` header. `.auth().oauth2(token)`.

`httpbin.org` has dedicated endpoints built exactly for practicing these:

```java
@Test
public void basicAuthentication() {
    // httpbin.org/basic-auth/{user}/{passwd} only returns 200
    // if you send EXACTLY that username/password
    given()
        .baseUri("https://httpbin.org")
        .auth()
        .basic("testuser", "testpass")
    .when()
        .get("/basic-auth/testuser/testpass")
    .then()
        .statusCode(200)
        .body("authenticated", equalTo(true))
        .body("user", equalTo("testuser"));
}

@Test
public void preemptiveBasicAuthentication() {
    given()
        .baseUri("https://httpbin.org")
        .auth()
        .preemptive()
        .basic("testuser", "testpass")
    .when()
        .get("/basic-auth/testuser/testpass")
    .then()
        .statusCode(200);
}

@Test
public void bearerTokenOAuth2() {
    // httpbin.org/bearer accepts ANY token and echoes it back — perfect for practicing oauth2()
    given()
        .baseUri("https://httpbin.org")
        .auth()
        .oauth2("sample-access-token-123")
    .when()
        .get("/bearer")
    .then()
        .statusCode(200)
        .body("authenticated", equalTo(true))
        .body("token", equalTo("sample-access-token-123"));
}
```

> For EventHub specifically: once you confirm the sign-in path from the Swagger UI (typically
> something like `POST /api/ems/auth/login`), extract the token like this, then reuse it as a
> Bearer token on subsequent calls:
> ```java
> String token =
>     given()
>         .baseUri("https://api.eventhub.rahulshettyacademy.com")
>         .contentType(ContentType.JSON)
>         .body("{ \"email\": \"user@test.com\", \"password\": \"Test@123\" }")
>     .when()
>         .post("/api/ems/auth/login")
>     .then()
>         .statusCode(200)
>         .extract()
>         .path("token"); // adjust field name to match the real response
>
> given()
>     .baseUri("https://api.eventhub.rahulshettyacademy.com")
>     .auth().oauth2(token)
> .when()
>     .get("/api/ems/events")
> .then()
>     .statusCode(200);
> ```

---

## 36. Serialization (Object → JSON)

**Serialization** means turning a Java object into JSON text. Instead of hand-building a JSON
string for a request body, build a POJO (§21) and hand it straight to `.body(...)` — Rest Assured
converts it automatically:

```java
@Test
public void serializationDemo() {
    Post newPost = new Post();
    newPost.setUserId(10);
    newPost.setTitle("Learning Rest Assured");
    newPost.setBody("Serialization sends this whole object as the JSON request body.");

    given()
        .baseUri("https://jsonplaceholder.typicode.com")
        .contentType(ContentType.JSON)
        .body(newPost)              // <-- Rest Assured serializes the POJO to JSON internally
    .when()
        .post("/posts")
    .then()
        .statusCode(201)
        .body("title", equalTo("Learning Rest Assured"))
        .body("userId", equalTo(10));
}
```

---

## 37. Deserialization (JSON → Object)

**Deserialization** is the reverse: turning a JSON response back into a Java object you can call
getters on, instead of pulling individual fields out with JSONPath one at a time:

```java
@Test
public void deserializationDemo() {
    Post post =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts/1")
        .then()
            .statusCode(200)
            .extract()
            .as(Post.class);         // <-- JSON response deserialized into a Post object

    System.out.println("Post title: " + post.getTitle());
    System.out.println("Post userId: " + post.getUserId());
}

@Test
public void deserializeNestedObject() {
    User user =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/users/1")
        .then()
            .statusCode(200)
            .extract()
            .as(User.class);

    System.out.println("User city: " + user.getAddress().getCity());
    System.out.println("Company: " + user.getCompany().getName());
}
```

---

## 38. Deserializing JSON Arrays into `List<T>`

The same idea as §37, but for an entire JSON array of objects at once — each element becomes one
POJO instance in a `List`:

```java
@Test
public void deserializeJsonArrayToList() {
    Response response =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts?userId=1");

    List<Post> posts = response.jsonPath().getList("", Post.class);

    System.out.println("Number of posts: " + posts.size());
    System.out.println("First post title: " + posts.get(0).getTitle());
}

@Test
public void deserializeUsersArray() {
    Response response =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/users");

    List<User> users = response.jsonPath().getList("", User.class);
    users.forEach(u -> System.out.println(u.getName() + " -> " + u.getAddress().getCity()));
}
```

---

## 39. Advanced JSONPath — Filtering

Rest Assured's JsonPath supports Groovy-style `findAll { ... }` closures — a compact way to filter
a collection down to only the elements matching a condition, without writing a manual Java loop:

```java
@Test
public void jsonPathFiltering() {
    Response response =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
        .when()
            .get("/posts");

    // Filter: only posts belonging to userId 1
    List<Map<String, ?>> userOnePosts =
        response.jsonPath().getList("findAll { it.userId == 1 }");

    System.out.println("Posts for user 1: " + userOnePosts.size());

    // Filter: titles longer than 40 characters
    List<String> longTitles =
        response.jsonPath().getList("findAll { it.title.length() > 40 }.title");

    System.out.println("Long titles found: " + longTitles.size());
}
```

`it` refers to "the current element being examined" — same idea as a lambda parameter, just
Groovy's default name for it.

---

## 40. PUT & DELETE Requests

§18 and §19 already bundled PUT and DELETE together with POST/GET as quick-start CRUD classes. Here
they're shown on their own, matching the topic-by-topic structure of the rest of this Part:

```java
@Test
public void putRequest() {
    Post updatedPost = new Post();
    updatedPost.setUserId(1);
    updatedPost.setTitle("Updated Title via PUT");
    updatedPost.setBody("Updated body content.");

    given()
        .baseUri("https://jsonplaceholder.typicode.com")
        .contentType(ContentType.JSON)
        .body(updatedPost)
    .when()
        .put("/posts/1")
    .then()
        .statusCode(200)
        .body("title", equalTo("Updated Title via PUT"));
}

@Test
public void deleteRequest() {
    given()
        .baseUri("https://jsonplaceholder.typicode.com")
    .when()
        .delete("/posts/1")
    .then()
        .statusCode(200); // jsonplaceholder returns 200 with an empty {} body
}
```

---

## 41. POST → Serialize → Send → Deserialize (Full Round Trip)

This ties §36 (serialization) and §37 (deserialization) together in one flow: build a POJO, send
it, and turn the server's response straight back into a POJO — the shape of a realistic API test.

```java
@Test
public void fullRoundTripSerializationDeserialization() {
    // 1. Build the object (this is what gets serialized)
    Post requestPost = new Post();
    requestPost.setUserId(99);
    requestPost.setTitle("Full round trip test");
    requestPost.setBody("Object -> JSON -> API -> JSON -> Object");

    // 2. Send it (serialization happens automatically) and deserialize the response
    Post responsePost =
        given()
            .baseUri("https://jsonplaceholder.typicode.com")
            .contentType(ContentType.JSON)
            .body(requestPost)
        .when()
            .post("/posts")
        .then()
            .statusCode(201)
            .extract()
            .as(Post.class);

    // 3. Work with the deserialized object directly
    System.out.println("New post id assigned by server: " + responsePost.getId());
    System.out.println("Echoed title: " + responsePost.getTitle());
}
```

---

## 42. Full Runnable Test Class

Everything from §22–§41 assembled into one file you can drop straight into
`src/test/java/tests/RestAssuredPart3And4Tests.java` and run with `mvn test`. This is a separate,
broader class from the CRUD-focused `CrudTests` in §19 — that one is a minimal quick-start; this
one is a fuller tour of every topic in Parts 3 & 4.

```java
package tests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import models.Post;
import models.User;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class RestAssuredPart3And4Tests {

    private static final String JSONPLACEHOLDER = "https://jsonplaceholder.typicode.com";
    private static final String HTTPBIN = "https://httpbin.org";

    // ---------- Part 3 ----------

    @Test
    public void statusCodeAndStatusLine() {
        given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts/1")
            .then().statusCode(200).statusLine(containsString("200"));
    }

    @Test
    public void headerValidation() {
        given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts/1")
            .then().header("Content-Type", containsString("application/json"));
    }

    @Test
    public void bodyAndNestedJsonPath() {
        given().baseUri(JSONPLACEHOLDER)
            .when().get("/users/7")
            .then().statusCode(200)
                   .body("address.city", equalTo("Wisokyburgh"));
    }

    @Test
    public void hamcrestMatchers() {
        given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts")
            .then().body("userId", hasItem(1))
                   .body("id", everyItem(greaterThan(0)));
    }

    @Test
    public void extractionVsValidation() {
        int id = given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts/1")
            .then().extract().path("id");
        org.testng.Assert.assertEquals(id, 1);
    }

    @Test
    public void responseTimeAndContentType() {
        given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts/1")
            .then().time(lessThan(3000L))
                   .contentType(ContentType.JSON);
    }

    @Test
    public void collectionSizeAndNegativeValidation() {
        given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts?userId=1")
            .then().body("$", hasSize(10))
                   .body("userId", everyItem(not(equalTo(2))));
    }

    // ---------- Part 4 ----------

    @Test
    public void basicAndBearerAuth() {
        given().baseUri(HTTPBIN).auth().basic("testuser", "testpass")
            .when().get("/basic-auth/testuser/testpass")
            .then().statusCode(200);

        given().baseUri(HTTPBIN).auth().oauth2("sample-token")
            .when().get("/bearer")
            .then().statusCode(200).body("token", equalTo("sample-token"));
    }

    @Test
    public void serializeAndDeserializeRoundTrip() {
        Post request = new Post();
        request.setUserId(99);
        request.setTitle("Round trip");
        request.setBody("Testing serialization + deserialization together");

        Post response = given().baseUri(JSONPLACEHOLDER)
            .contentType(ContentType.JSON)
            .body(request)
            .when().post("/posts")
            .then().statusCode(201)
            .extract().as(Post.class);

        org.testng.Assert.assertEquals(response.getTitle(), "Round trip");
    }

    @Test
    public void deserializeArrayAndFilter() {
        Response response = given().baseUri(JSONPLACEHOLDER)
            .when().get("/posts");

        List<Post> posts = response.jsonPath().getList("", Post.class);
        org.testng.Assert.assertEquals(posts.size(), 100);

        List<Map<String, ?>> userOnePosts =
            response.jsonPath().getList("findAll { it.userId == 1 }");
        org.testng.Assert.assertEquals(userOnePosts.size(), 10);
    }

    @Test
    public void putAndDeleteRequests() {
        Post updated = new Post();
        updated.setUserId(1);
        updated.setTitle("Updated via PUT");
        updated.setBody("Updated body");

        given().baseUri(JSONPLACEHOLDER)
            .contentType(ContentType.JSON)
            .body(updated)
            .when().put("/posts/1")
            .then().statusCode(200).body("title", equalTo("Updated via PUT"));

        given().baseUri(JSONPLACEHOLDER)
            .when().delete("/posts/1")
            .then().statusCode(200);
    }
}
```

---

## Part 3 & 4 — Quick Revision

```text
RESPONSE VALIDATION                    ADVANCED FEATURES
├── statusCode()                       ├── Authentication
├── statusLine()                       │   ├── basic() / preemptive()
├── header() / headers                 │   └── oauth2() (Bearer)
├── contentType()                      ├── Serialization
├── body() + Hamcrest                  │   └── Object → JSON (POJO in .body())
├── time()                             ├── Deserialization
└── JSONPath (nested + arrays)         │   ├── .as(Class)
                                        │   └── jsonPath().getList("", Class)
EXTRACTION                             ├── Advanced JSONPath
├── extract().path()                   │   └── findAll { } filtering
├── extract().header()                 └── PUT / DELETE
├── extract().cookie()
└── response.jsonPath().getList()
```

**Core takeaway:** Part 3 teaches you to **validate and pull data out of** a response.
Part 4 teaches you to **authenticate, and move data cleanly between Java objects and JSON**
in both directions — everything you need for a real, production-style API test suite.

---

## Final Takeaway — All 4 Parts

```text
Part 1: Fundamentals        Part 2: Requests/Responses     Part 3: Validation           Part 4: Advanced
├── given/when/then          ├── Response object            ├── statusCode/header/body   ├── Auth (basic/bearer)
├── HTTP methods              ├── JSONPath basics             ├── Hamcrest matchers        ├── Serialization
├── RequestSpecification      ├── Advantages/Disadvantages    ├── extract() vs body()      ├── Deserialization
└── Params/Headers/Body       └── Mental model                └── time()/contentType()     └── Advanced JSONPath, PUT/DELETE
```

> Across all four parts: Rest Assured lets you **build a request** (given), **send it** (when),
> **validate the response** (then), **extract data from it**, and — with authentication and
> serialization — do all of this against real, secured, structured APIs in clean, readable
> Java code.

---

## Glossary

| Term | Meaning |
|---|---|
| **REST API** | A web service you interact with via HTTP requests to URLs ("endpoints"), usually exchanging JSON. |
| **Endpoint** | A specific URL path an API exposes, e.g. `/posts/1`. |
| **Base URI** | The root of an API's URL, e.g. `https://jsonplaceholder.typicode.com` — set once via `.baseUri(...)` instead of repeating it on every request. |
| **HTTP method** | The verb describing what you want to do to an endpoint: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, etc. (§6) |
| **Status code** | 3-digit number the server returns describing the outcome, e.g. `200 OK`, `404 Not Found`. (§22) |
| **Header** | Metadata sent with a request or response, separate from its body content, e.g. `Content-Type`. (§8, §23) |
| **Query parameter** | Extra data appended to a URL after `?`, e.g. `?page=2`. (§7) |
| **Path parameter** | Part of the URL path itself that identifies a specific resource, e.g. the `1` in `/users/1`. (§7) |
| **Request body** | The data sent along with a POST/PUT/PATCH request, typically JSON. (§9) |
| **JSON** | JavaScript Object Notation — a text format for structured data using key–value pairs, objects `{}`, and arrays `[]`. (§9) |
| **JSONPath** | A query syntax for locating a value inside a JSON document by describing where it lives. (§11) |
| **DSL** | Domain-Specific Language — a small, focused syntax for one job; Rest Assured's `given/when/then` is one. (§4) |
| **POJO** | Plain Old Java Object — a simple class with fields + getters/setters, no framework baggage. (§21) |
| **Serialization** | Converting a Java object into JSON (for a request body). (§36) |
| **Deserialization** | Converting a JSON response back into a Java object. (§37) |
| **Hamcrest matcher** | A readable assertion helper, e.g. `equalTo(1)`, `containsString("x")`, used as the second argument to `.body(...)`. (§24) |
| **Assertion** | A pass/fail check on a value — "this must be true, or the test fails." |
| **Extraction** | Pulling a value out of a response to use it, as opposed to asserting on it. (§29) |
| **Cookie** | A small piece of data the server asks the client to store and resend on future requests (often for sessions/auth). (§30) |
| **TestNG** | The Java testing framework used throughout this file (`@Test` annotation, `mvn test` runs it via Surefire). |
| **Static import** | `import static ...` — lets you call `given()` instead of `RestAssured.given()`. (§16) |

---
