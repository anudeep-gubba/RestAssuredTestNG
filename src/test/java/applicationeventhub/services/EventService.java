package applicationeventhub.services;

import apiframework.core.ApiClient;
import apiframework.core.ApiRequest;
import apiframework.core.ApiResponse;

import java.util.Map;

/**
 * Business-facing wrapper around {@code /events*}. All event endpoints require
 * a bearer token in practice (each account only sees its own created events,
 * plus the platform's shared seed events).
 */
public class EventService {

    private final ApiClient apiClient;

    public EventService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public ApiResponse list(String token, Map<String, ?> queryParams) {
        return apiClient.execute(ApiRequest.get("/events").bearerToken(token).queryParams(queryParams));
    }

    public ApiResponse listWithoutToken() {
        return apiClient.execute(ApiRequest.get("/events"));
    }

    public ApiResponse create(String token, Map<String, Object> body) {
        return apiClient.execute(ApiRequest.post("/events").bearerToken(token).body(body));
    }

    public ApiResponse getById(String token, int id) {
        return apiClient.execute(ApiRequest.get("/events/{id}").bearerToken(token).pathParam("id", id));
    }

    public ApiResponse update(String token, int id, Map<String, Object> body) {
        return apiClient.execute(ApiRequest.put("/events/{id}").bearerToken(token).pathParam("id", id).body(body));
    }

    public ApiResponse delete(String token, int id) {
        return apiClient.execute(ApiRequest.delete("/events/{id}").bearerToken(token).pathParam("id", id));
    }
}
