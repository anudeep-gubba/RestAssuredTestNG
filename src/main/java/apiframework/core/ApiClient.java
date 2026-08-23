package apiframework.core;

import apiframework.config.ConfigManager;
import apiframework.reporting.ReportRecorder;
import apiframework.secrets.SecretStore;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.http.Method;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * The single place that talks to Rest Assured. Every service goes through
 * {@link #execute(ApiRequest)} — nobody else builds a request specification,
 * touches timeouts/retries, or logs a request/response by hand.
 */
public final class ApiClient {

    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ConfigManager config;

    public ApiClient() {
        this.config = ConfigManager.getInstance();
    }

    public ApiResponse execute(ApiRequest request) {
        if (request.getMethod() == Method.GET && config.getRetryCount() > 0) {
            Response response = RetryPolicy.execute(
                    () -> doExecute(request),
                    r -> r.statusCode() >= 500,
                    config.getRetryCount(),
                    config.getRetryDelayMs());
            return new ApiResponse(response);
        }
        return new ApiResponse(doExecute(request));
    }

    private Response doExecute(ApiRequest request) {
        RequestSpecification spec = given()
                .baseUri(config.getBaseUrl())
                .config(io.restassured.config.RestAssuredConfig.config()
                        .httpClient(io.restassured.config.HttpClientConfig.httpClientConfig()
                                .setParam("http.connection.timeout", config.getRequestTimeoutMs())
                                .setParam("http.socket.timeout", config.getRequestTimeoutMs())))
                .headers(request.getHeaders())
                .queryParams(request.getQueryParams())
                .pathParams(request.getPathParams());

        if (request.getBody() != null) {
            spec = spec.contentType("application/json").body(request.getBody());
        }

        long start = System.currentTimeMillis();
        Response response = spec.request(request.getMethod(), request.getEndpoint());
        long durationMs = System.currentTimeMillis() - start;

        logAndReport(request, response, durationMs);
        return response;
    }

    /**
     * Logs the call to both slf4j and the report, immediately — not buffered for
     * later — so the report reads in the same order the test actually ran: this call's
     * details appear right here, before whatever {@code verify*} calls the caller makes
     * against the returned {@link ApiResponse} log their own pass/fail lines straight
     * after.
     *
     * <p>Request/response bodies are always logged, to both destinations — this is not
     * an opt-in a config file can turn off. {@link SecretStore#redact} still masks
     * sensitive fields (and {@link #formatHeaders} masks the Authorization header
     * outright), and a very large response body is still truncated, before either
     * reaches either destination.</p>
     */
    private void logAndReport(ApiRequest request, Response response, long durationMs) {
        String url = config.getBaseUrl() + request.getEndpoint();
        int statusCode = response.statusCode();
        log.info("{} {} -> {} ({} ms)", request.getMethod(), url, statusCode, durationMs);

        String requestBody = request.getBody() != null ? SecretStore.redact(toJson(request.getBody())) : null;
        if (requestBody != null) {
            log.info("Request: {}", requestBody);
        }

        String body = response.getBody().asPrettyString();
        if (body != null && body.length() > 4000) {
            body = body.substring(0, 4000) + "... (truncated)";
        }
        String responseBody = SecretStore.redact(body);
        log.info("Response: {}", responseBody);

        ReportRecorder.logApiCall(request.getMethod().name(), request.getEndpoint(), url, statusCode, durationMs,
                formatHeaders(request.getHeaders()), requestBody, responseBody);
    }

    /** Formats headers as {@code "Name: value"} lines for the report, masking the Authorization value outright rather than relying on {@link SecretStore#redact}, which only matches quoted JSON fields, not a raw header line. */
    private String formatHeaders(Map<String, Object> headers) {
        if (headers == null || headers.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        headers.forEach((name, value) -> {
            String shown = "Authorization".equalsIgnoreCase(name) ? "***REDACTED***" : String.valueOf(value);
            sb.append(name).append(": ").append(shown).append('\n');
        });
        return sb.toString().stripTrailing();
    }

    /**
     * Serializes a request body to real JSON for display (rather than Java's {@code Map.toString()}
     * shape) so {@link SecretStore#redact(String)} — which matches quoted JSON fields — can find
     * and mask password/token/secret values in it before it reaches the report.
     */
    private String toJson(Object body) {
        try {
            return MAPPER.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            return String.valueOf(body);
        }
    }
}
