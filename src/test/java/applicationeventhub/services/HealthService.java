package applicationeventhub.services;

import apiframework.core.ApiClient;
import apiframework.core.ApiRequest;
import apiframework.core.ApiResponse;

/**
 * Business-facing wrapper around the public, unauthenticated {@code /health}
 * and {@code /config} endpoints.
 */
public class HealthService {

    private final ApiClient apiClient;

    public HealthService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public ApiResponse health() {
        return apiClient.execute(ApiRequest.get("/health"));
    }

    public ApiResponse config() {
        return apiClient.execute(ApiRequest.get("/config"));
    }
}
