package applicationeventhub.base;

import apiframework.core.ApiClient;
import apiframework.data.TestDataManager;
import applicationeventhub.auth.AuthManager;
import applicationeventhub.services.AuthService;
import applicationeventhub.services.BookingService;
import applicationeventhub.services.EventService;
import applicationeventhub.services.HealthService;
import org.testng.annotations.BeforeClass;

/**
 * Everything a test class needs, already wired: services to call and test data
 * to read. Extending this is the only setup a tester has to do — no request
 * specs, no token handling, no reporting boilerplate.
 *
 * <p>One {@link AuthManager} sandbox user is registered per test class (per
 * thread, under TestNG's {@code parallel="classes"} execution) so classes never
 * see each other's events/bookings.</p>
 *
 * <p>This class, and everything under {@code applicationeventhub}, is the only
 * EventHub-specific part of the project. To reuse the framework (under
 * {@code apiframework} in src/main) for a different API, delete this package
 * and the {@code applicationeventhub} test resources and write a new one.</p>
 */
public abstract class BaseTest {

    /** Classpath folder (relative to the test resources root) holding this application's JSON test data. */
    private static final String TEST_DATA_DIR = "applicationeventhub/testdata";

    protected final ApiClient apiClient = new ApiClient();
    protected final AuthService authService = new AuthService(apiClient);
    protected final EventService eventService = new EventService(apiClient);
    protected final BookingService bookingService = new BookingService(apiClient);
    protected final HealthService healthService = new HealthService(apiClient);
    protected final TestDataManager testData = new TestDataManager(TEST_DATA_DIR);
    protected final AuthManager authManager = new AuthManager(authService);

    protected String token;

    @BeforeClass(alwaysRun = true)
    public void authenticateSandboxUser() {
        token = authManager.getToken();
    }
}
