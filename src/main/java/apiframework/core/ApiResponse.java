package apiframework.core;

import apiframework.reporting.ReportRecorder;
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
 * reads correctly in TestNG's own results.</p>
 *
 * <p>Each {@code verify*} also logs its own outcome to the report via {@link #pass}/
 * {@link #fail} as a plain Expected/Actual pair, labeled by check type ("Status Code",
 * "Field Value", ...) — not a technical assertion sentence — so a test that makes
 * several assertions shows exactly which check ran and which one failed.</p>
 */
public final class ApiResponse {

    private final Response response;

    public ApiResponse(Response response) {
        this.response = response;
    }

    public ApiResponse verifyStatusCode(int expected) {
        int actual = response.statusCode();
        if (actual != expected) {
            fail("Status Code", String.valueOf(expected), String.valueOf(actual),
                    "Response body: " + response.getBody().asPrettyString());
        }
        pass("Status Code", String.valueOf(expected), String.valueOf(actual));
        return this;
    }

    public ApiResponse verifyField(String jsonPath, Object expected) {
        Object actual = response.jsonPath().get(jsonPath);
        String expectedStr = String.valueOf(expected);
        String actualStr = String.valueOf(actual);
        if (!Objects.equals(actualStr, expectedStr)) {
            fail("Field: " + jsonPath, expectedStr, actualStr, null);
        }
        pass("Field: " + jsonPath, expectedStr, actualStr);
        return this;
    }

    public ApiResponse verifyFieldExists(String jsonPath) {
        Object actual = response.jsonPath().get(jsonPath);
        if (actual == null) {
            fail("Field Exists: " + jsonPath, "exists", "absent", null);
        }
        pass("Field Exists: " + jsonPath, "exists", "exists (" + actual + ")");
        return this;
    }

    public ApiResponse verifyFieldNotExists(String jsonPath) {
        Object actual = response.jsonPath().get(jsonPath);
        if (actual != null) {
            fail("Field Absent: " + jsonPath, "absent", String.valueOf(actual), null);
        }
        pass("Field Absent: " + jsonPath, "absent", "absent");
        return this;
    }

    public ApiResponse verifyListSize(String jsonPath, int expected) {
        List<?> list = response.jsonPath().getList(jsonPath);
        int actual = list == null ? 0 : list.size();
        if (actual != expected) {
            fail("List Size: " + jsonPath, String.valueOf(expected), String.valueOf(actual), null);
        }
        pass("List Size: " + jsonPath, String.valueOf(expected), String.valueOf(actual));
        return this;
    }

    public ApiResponse verifyEachElement(String jsonPath, String fieldName, Object expected) {
        List<?> values = response.jsonPath().getList(jsonPath + "." + fieldName);
        String label = "List Field: " + jsonPath + "." + fieldName;
        String expectedStr = "every element = " + expected;
        if (values == null || values.isEmpty()) {
            fail(label, expectedStr, "(empty list)", null);
        }
        for (Object actual : values) {
            if (!Objects.equals(String.valueOf(actual), String.valueOf(expected))) {
                fail(label, expectedStr, "found " + actual, null);
            }
        }
        pass(label, expectedStr, values.size() + " elements matched");
        return this;
    }

    public ApiResponse verifyHeader(String name, String expected) {
        String actual = response.getHeader(name);
        if (!Objects.equals(actual, expected)) {
            fail("Header: " + name, expected, actual, null);
        }
        pass("Header: " + name, expected, actual);
        return this;
    }

    public ApiResponse verifyResponseTimeUnder(long millis) {
        long actual = response.getTime();
        String expectedStr = "< " + millis + " ms";
        if (actual > millis) {
            fail("Response Time", expectedStr, actual + " ms", null);
        }
        pass("Response Time", expectedStr, actual + " ms");
        return this;
    }

    public ApiResponse verifyJsonSchema(String classpathSchemaPath) {
        String label = "JSON Schema: " + classpathSchemaPath;
        try {
            response.then().assertThat().body(JsonSchemaValidator.matchesJsonSchemaInClasspath(classpathSchemaPath));
        } catch (AssertionError e) {
            fail(label, "matches schema", "does not match", e.getMessage());
        }
        pass(label, "matches schema", "matches");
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

    /** Logs a passing check, labeled {@code label}, as an Expected/Actual pair on the current test's report record. */
    private void pass(String label, String expected, String actual) {
        ReportRecorder.logAssertion(label, true, expected, actual, null);
    }

    /**
     * Logs a failing check, labeled {@code label}, as an Expected/Actual pair (plus
     * optional {@code detail}, e.g. a response body dump) on the current test's report
     * record, then throws it as an {@link AssertionError} so TestNG still sees a normal
     * assertion failure.
     */
    private void fail(String label, String expected, String actual, String detail) {
        ReportRecorder.logAssertion(label, false, expected, actual, detail);
        String message = label + " — expected <" + expected + "> but was <" + actual + ">"
                + (detail != null ? ". " + detail : "");
        throw new AssertionError(message);
    }
}
