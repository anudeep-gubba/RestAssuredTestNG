package apiframework.core;

import io.restassured.module.jsv.JsonSchemaValidator;
import io.restassured.response.Response;

import java.util.List;
import java.util.Objects;

/**
 * Fluent wrapper around a Rest Assured {@link Response}. This is the only response
 * type a tester ever sees — no Rest Assured API leaks past this class.
 *
 * <p>Every {@code verify*} method returns {@code this}, so checks chain, and every
 * failure throws a plain {@link AssertionError} with a descriptive message so it
 * reads correctly in both TestNG's results and the Extent report.</p>
 */
public final class ApiResponse {

    private final Response response;

    public ApiResponse(Response response) {
        this.response = response;
    }

    public ApiResponse verifyStatusCode(int expected) {
        int actual = response.statusCode();
        if (actual != expected) {
            throw new AssertionError("Expected status code <" + expected + "> but was <" + actual
                    + ">. Response body: " + response.getBody().asPrettyString());
        }
        return this;
    }

    public ApiResponse verifyField(String jsonPath, Object expected) {
        Object actual = response.jsonPath().get(jsonPath);
        if (!Objects.equals(String.valueOf(actual), String.valueOf(expected))) {
            throw new AssertionError("Expected field [" + jsonPath + "] to be <" + expected
                    + "> but was <" + actual + ">");
        }
        return this;
    }

    public ApiResponse verifyFieldExists(String jsonPath) {
        Object actual = response.jsonPath().get(jsonPath);
        if (actual == null) {
            throw new AssertionError("Expected field [" + jsonPath + "] to exist but it was null/absent");
        }
        return this;
    }

    public ApiResponse verifyFieldNotExists(String jsonPath) {
        Object actual = response.jsonPath().get(jsonPath);
        if (actual != null) {
            throw new AssertionError("Expected field [" + jsonPath + "] to be absent but found <" + actual + ">");
        }
        return this;
    }

    public ApiResponse verifyListSize(String jsonPath, int expected) {
        List<?> list = response.jsonPath().getList(jsonPath);
        int actual = list == null ? 0 : list.size();
        if (actual != expected) {
            throw new AssertionError("Expected list [" + jsonPath + "] to have size <" + expected
                    + "> but was <" + actual + ">");
        }
        return this;
    }

    public ApiResponse verifyEachElement(String jsonPath, String fieldName, Object expected) {
        List<?> values = response.jsonPath().getList(jsonPath + "." + fieldName);
        if (values == null || values.isEmpty()) {
            throw new AssertionError("Expected list [" + jsonPath + "] to be non-empty to verify field [" + fieldName + "]");
        }
        for (Object actual : values) {
            if (!Objects.equals(String.valueOf(actual), String.valueOf(expected))) {
                throw new AssertionError("Expected every [" + fieldName + "] in [" + jsonPath + "] to be <" + expected
                        + "> but found <" + actual + ">");
            }
        }
        return this;
    }

    public ApiResponse verifyHeader(String name, String expected) {
        String actual = response.getHeader(name);
        if (!Objects.equals(actual, expected)) {
            throw new AssertionError("Expected header [" + name + "] to be <" + expected + "> but was <" + actual + ">");
        }
        return this;
    }

    public ApiResponse verifyResponseTimeUnder(long millis) {
        long actual = response.getTime();
        if (actual > millis) {
            throw new AssertionError("Expected response time under <" + millis + "ms> but was <" + actual + "ms>");
        }
        return this;
    }

    public ApiResponse verifyJsonSchema(String classpathSchemaPath) {
        response.then().assertThat().body(JsonSchemaValidator.matchesJsonSchemaInClasspath(classpathSchemaPath));
        return this;
    }

    public int statusCode() {
        return response.statusCode();
    }

    public <T> T extract(String jsonPath) {
        return response.jsonPath().get(jsonPath);
    }

    public <T> T as(Class<T> type) {
        return response.as(type);
    }

    public String asPrettyString() {
        return response.getBody().asPrettyString();
    }

    /** Escape hatch for the rare case a test genuinely needs the raw Rest Assured response. */
    public Response raw() {
        return response;
    }
}
