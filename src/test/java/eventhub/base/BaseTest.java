package eventhub.base;

import eventhub.auth.AuthManager;
import eventhub.core.ApiClient;
import eventhub.data.TestDataManager;
import eventhub.services.AuthService;
import eventhub.services.BookingService;
import eventhub.services.EventService;
import eventhub.services.HealthService;
import org.testng.annotations.BeforeClass;

/**
 * Everything a test class needs, already wired: services to call and test data
 * to read. Extending this is the only setup a tester has to do — no request
 * specs, no token handling, no reporting boilerplate.
 *
 * <p>One {@link AuthManager} sandbox user is registered per test class (per
 * thread, under TestNG's {@code parallel="classes"} execution) so classes never
 * see each other's events/bookings.</p>
 */
public abstract class BaseTest {

    protected final ApiClient apiClient = new ApiClient();
    protected final AuthService authService = new AuthService(apiClient);
    protected final EventService eventService = new EventService(apiClient);
    protected final BookingService bookingService = new BookingService(apiClient);
    protected final HealthService healthService = new HealthService(apiClient);
    protected final TestDataManager testData = new TestDataManager();
    protected final AuthManager authManager = new AuthManager(authService);

    protected String token;

    @BeforeClass(alwaysRun = true)
    public void authenticateSandboxUser() {
        token = authManager.getToken();
    }
}
