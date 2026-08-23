package applicationeventhub.tests;

import applicationeventhub.base.BaseTest;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Coverage for {@code /auth/register}, {@code /auth/login} and {@code /auth/me}:
 * positive registration/login flows plus the validation and authorization
 * failures around them.
 */
public class AuthTests extends BaseTest {

    @Test(groups = {"smoke", "regression", "auth"}, description = "A new user can register and receives a usable JWT")
    public void registerNewUser_returns201AndToken() {
        Map<String, Object> body = testData.getMap("users.validUser");

        authService.register(body)
                .verifyStatusCode(201)
                .verifyField("success", true)
                .verifyFieldExists("token")
                .verifyFieldExists("user.id")
                .verifyField("user.email", body.get("email"));
    }

    @Test(groups = {"regression", "auth"}, description = "Registering the same email twice is rejected")
    public void registerDuplicateEmail_returns400() {
        Map<String, Object> body = testData.getMap("users.validUser");

        authService.register(body).verifyStatusCode(201);
        authService.register(body)
                .verifyStatusCode(400)
                .verifyField("success", false);
    }

    @Test(groups = {"regression", "auth"}, description = "Registering with an invalid email format fails validation")
    public void registerInvalidEmail_returns400Validation() {
        authService.register(testData.getMap("users.invalidEmailUser"))
                .verifyStatusCode(400)
                .verifyField("success", false);
    }

    @Test(groups = {"regression", "auth"}, description = "Registering with a too-short password fails validation")
    public void registerShortPassword_returns400Validation() {
        authService.register(testData.getMap("users.shortPasswordUser"))
                .verifyStatusCode(400)
                .verifyField("success", false);
    }

    @Test(groups = {"smoke", "regression", "auth"}, description = "A registered user can log back in and receives a token")
    public void login_validCredentials_returns200AndToken() {
        Map<String, Object> user = testData.getMap("users.validUser");
        authService.register(user).verifyStatusCode(201);

        authService.login(user)
                .verifyStatusCode(200)
                .verifyField("success", true)
                .verifyFieldExists("token")
                .verifyField("user.email", user.get("email"));
    }

    @Test(groups = {"regression", "auth"}, description = "Logging in with the wrong password is rejected")
    public void login_wrongPassword_returns400() {
        Map<String, Object> user = testData.getMap("users.validUser");
        authService.register(user).verifyStatusCode(201);

        authService.login(Map.of("email", user.get("email"), "password", "TotallyWrongPassword"))
                .verifyStatusCode(400)
                .verifyField("success", false);
    }

    @Test(groups = {"regression", "auth"}, description = "Logging in with an email that was never registered is rejected")
    public void login_nonExistentUser_returns400() {
        authService.login(Map.of("email", "nobody.here@example.com", "password", "Secret123"))
                .verifyStatusCode(400)
                .verifyField("success", false);
    }

    @Test(groups = {"smoke", "regression", "auth"}, description = "GET /auth/me with a valid token returns the token's identity")
    public void authMe_withValidToken_returnsUser() {
        authService.me(token)
                .verifyStatusCode(200)
                .verifyField("success", true)
                .verifyField("user.userId", authManager.getUserId())
                .verifyField("user.email", authManager.getEmail());
    }

    @Test(groups = {"regression", "auth"}, description = "GET /auth/me without a token is rejected")
    public void authMe_withoutToken_returns401() {
        authService.meWithoutToken()
                .verifyStatusCode(401)
                .verifyField("success", false);
    }
}
