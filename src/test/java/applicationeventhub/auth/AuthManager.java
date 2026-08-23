package applicationeventhub.auth;

import apiframework.data.DataGenerator;
import applicationeventhub.services.AuthService;

/**
 * Centralized authentication for the EventHub application. EventHub gives every
 * registered user a fully isolated data sandbox, so this leans on that: each
 * thread gets its own throwaway account, registered once and cached for reuse.
 * That gives parallel test classes complete data isolation for free — no manual
 * token plumbing, no shared mutable state, no cross-test contamination.
 *
 * <p>This class is application-specific (it knows EventHub's register contract)
 * and lives under {@code applicationeventhub}, not the generic framework.</p>
 */
public final class AuthManager {

    private static final ThreadLocal<String> TOKEN = new ThreadLocal<>();
    private static final ThreadLocal<Integer> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> EMAIL = new ThreadLocal<>();

    private final AuthService authService;

    public AuthManager(AuthService authService) {
        this.authService = authService;
    }

    /** Returns the cached token for this thread, registering a fresh sandbox user if needed. */
    public String getToken() {
        if (TOKEN.get() == null) {
            registerNewSandboxUser();
        }
        return TOKEN.get();
    }

    public int getUserId() {
        getToken();
        return USER_ID.get();
    }

    public String getEmail() {
        getToken();
        return EMAIL.get();
    }

    /** Discards the cached identity for this thread; the next {@link #getToken()} registers a new one. */
    public void reset() {
        TOKEN.remove();
        USER_ID.remove();
        EMAIL.remove();
    }

    private void registerNewSandboxUser() {
        String email = DataGenerator.randomEmail();
        String password = "Fw@" + DataGenerator.randomAlphanumeric(8);

        var body = java.util.Map.<String, Object>of("email", email, "password", password);
        var response = authService.register(body).verifyStatusCode(201);

        TOKEN.set(response.extract("token"));
        USER_ID.set(response.extract("user.id"));
        EMAIL.set(email);
    }
}
