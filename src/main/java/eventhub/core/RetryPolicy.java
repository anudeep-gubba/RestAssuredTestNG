package eventhub.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

/**
 * Minimal retry helper. Only ever applied to idempotent calls (GET) inside
 * {@link ApiClient} — retrying a POST/PUT/DELETE could duplicate side effects
 * (e.g. double-book tickets), so those always run exactly once.
 */
public final class RetryPolicy {

    private static final Logger log = LoggerFactory.getLogger(RetryPolicy.class);

    private RetryPolicy() {
    }

    /**
     * Executes {@code action}, retrying up to {@code maxRetries} additional times
     * when {@code shouldRetry} matches the returned response, or when the call throws.
     */
    public static <T> T execute(Supplier<T> action, java.util.function.Predicate<T> shouldRetry,
                                 int maxRetries, long delayMs) {
        RuntimeException lastError = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                T result = action.get();
                if (attempt == maxRetries || !shouldRetry.test(result)) {
                    return result;
                }
                log.warn("Retryable response on attempt {}/{}, retrying in {}ms", attempt + 1, maxRetries + 1, delayMs);
            } catch (RuntimeException e) {
                lastError = e;
                if (attempt == maxRetries) {
                    throw e;
                }
                log.warn("Call threw {} on attempt {}/{}, retrying in {}ms", e.getClass().getSimpleName(),
                        attempt + 1, maxRetries + 1, delayMs);
            }
            sleep(delayMs);
        }
        // Unreachable in practice: loop always returns or throws above.
        throw lastError != null ? lastError : new IllegalStateException("Retry loop exited unexpectedly");
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
