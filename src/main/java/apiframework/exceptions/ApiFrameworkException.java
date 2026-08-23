package apiframework.exceptions;

/**
 * Unchecked exception for framework-level failures (configuration, test data,
 * request execution) that are not themselves test assertion failures.
 */
public class ApiFrameworkException extends RuntimeException {

    public ApiFrameworkException(String message) {
        super(message);
    }

    public ApiFrameworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
