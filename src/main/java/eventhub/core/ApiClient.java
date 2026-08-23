package eventhub.core;

import eventhub.config.ConfigManager;
import eventhub.reporting.ReportContext;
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

    private void logAndReport(ApiRequest request, Response response, long durationMs) {
        String url = config.getBaseUrl() + request.getEndpoint();
        log.info("{} {} -> {} ({} ms)", request.getMethod(), url, response.statusCode(), durationMs);

        StringBuilder summary = new StringBuilder();
        summary.append("<b>").append(request.getMethod()).append(" ").append(url).append("</b>")
                .append(" &rarr; <b>").append(response.statusCode()).append("</b> (").append(durationMs).append(" ms)");

        if (config.logRequestBody() && request.getBody() != null) {
            summary.append("<br/><i>Request:</i> ").append(escape(String.valueOf(request.getBody())));
        }
        if (config.logResponseBody()) {
            String body = response.getBody().asPrettyString();
            if (body != null && body.length() > 4000) {
                body = body.substring(0, 4000) + "... (truncated)";
            }
            summary.append("<br/><i>Response:</i> ").append(escape(body));
        }
        ReportContext.logCall(summary.toString());
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
