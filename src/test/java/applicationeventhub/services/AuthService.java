package applicationeventhub.services;

import apiframework.core.ApiClient;
import apiframework.core.ApiRequest;
import apiframework.core.ApiResponse;

import java.util.Map;

/**
 * Business-facing wrapper around {@code /auth/*}. Tests call these methods and
 * never build a request specification or manage headers themselves.
 */
public class AuthService {

    private final ApiClient apiClient;

    public AuthService(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public ApiResponse register(Map<String, Object> body) {
        return apiClient.execute(ApiRequest.post("/auth/register").body(body));
    }

    public ApiResponse login(Map<String, Object> body) {
        return apiClient.execute(ApiRequest.post("/auth/login").body(body));
    }

    public ApiResponse me(String token) {
        return apiClient.execute(ApiRequest.get("/auth/me").bearerToken(token));
    }

    public ApiResponse meWithoutToken() {
        return apiClient.execute(ApiRequest.get("/auth/me"));
    }
}
