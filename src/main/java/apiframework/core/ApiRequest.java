package apiframework.core;

import io.restassured.http.Method;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A plain, fluent description of a single HTTP call — endpoint, method, headers,
 * params and body. Building one of these involves no Rest Assured knowledge;
 * {@link ApiClient} is the only place that translates it into an actual request.
 */
public final class ApiRequest {

    private final Method method;
    private final String endpoint;
    private final Map<String, Object> headers = new LinkedHashMap<>();
    private final Map<String, Object> queryParams = new LinkedHashMap<>();
    private final Map<String, Object> pathParams = new LinkedHashMap<>();
    private Object body;

    private ApiRequest(Method method, String endpoint) {
        this.method = method;
        this.endpoint = endpoint;
    }

    public static ApiRequest get(String endpoint) {
        return new ApiRequest(Method.GET, endpoint);
    }

    public static ApiRequest post(String endpoint) {
        return new ApiRequest(Method.POST, endpoint);
    }

    public static ApiRequest put(String endpoint) {
        return new ApiRequest(Method.PUT, endpoint);
    }

    public static ApiRequest patch(String endpoint) {
        return new ApiRequest(Method.PATCH, endpoint);
    }

    public static ApiRequest delete(String endpoint) {
        return new ApiRequest(Method.DELETE, endpoint);
    }

    public ApiRequest header(String name, Object value) {
        if (value != null) {
            headers.put(name, value);
        }
        return this;
    }

    public ApiRequest bearerToken(String token) {
        return header("Authorization", "Bearer " + token);
    }

    public ApiRequest queryParam(String name, Object value) {
        if (value != null) {
            queryParams.put(name, value);
        }
        return this;
    }

    public ApiRequest queryParams(Map<String, ?> params) {
        if (params != null) {
            params.forEach(this::queryParam);
        }
        return this;
    }

    public ApiRequest pathParam(String name, Object value) {
        pathParams.put(name, value);
        return this;
    }

    public ApiRequest body(Object body) {
        this.body = body;
        return this;
    }

    public Method getMethod() {
        return method;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public Map<String, Object> getHeaders() {
        return headers;
    }

    public Map<String, Object> getQueryParams() {
        return queryParams;
    }

    public Map<String, Object> getPathParams() {
        return pathParams;
    }

    public Object getBody() {
        return body;
    }
}
