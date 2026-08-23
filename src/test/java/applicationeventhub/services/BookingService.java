package applicationeventhub.services;

import apiframework.core.ApiClient;
import apiframework.core.ApiRequest;
import apiframework.core.ApiResponse;

import java.util.Map;

/**
 * Business-facing wrapper around {@code /bookings*}.
 */
public class BookingService {

    private final ApiClient apiClient;

    public BookingService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public ApiResponse list(String token, Map<String, ?> queryParams) {
        return apiClient.execute(ApiRequest.get("/bookings").bearerToken(token).queryParams(queryParams));
    }

    public ApiResponse listWithoutToken() {
        return apiClient.execute(ApiRequest.get("/bookings"));
    }

    public ApiResponse create(String token, Map<String, Object> body) {
        return apiClient.execute(ApiRequest.post("/bookings").bearerToken(token).body(body));
    }

    public ApiResponse getById(String token, int id) {
        return apiClient.execute(ApiRequest.get("/bookings/{id}").bearerToken(token).pathParam("id", id));
    }

    public ApiResponse getByRef(String token, String ref) {
        return apiClient.execute(ApiRequest.get("/bookings/ref/{ref}").bearerToken(token).pathParam("ref", ref));
    }

    public ApiResponse cancel(String token, int id) {
        return apiClient.execute(ApiRequest.delete("/bookings/{id}").bearerToken(token).pathParam("id", id));
    }
}
