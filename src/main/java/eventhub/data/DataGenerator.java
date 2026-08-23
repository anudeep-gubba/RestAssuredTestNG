package eventhub.data;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Generates random/dynamic values for test data placeholders. Kept deliberately
 * small — just what {@link TestDataManager} needs to resolve {@code ${...}} tokens.
 */
public final class DataGenerator {

    private static final String ALPHANUMERIC = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final AtomicLong SEQUENCE = new AtomicLong(System.currentTimeMillis());

    private DataGenerator() {
    }

    public static String randomEmail() {
        return "fw.qa." + uniqueSuffix() + "@example.com";
    }

    public static String randomAlphanumeric(int length) {
        Random random = ThreadLocalRandom.current();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHANUMERIC.charAt(random.nextInt(ALPHANUMERIC.length())));
        }
        return sb.toString();
    }

    public static String randomPhone() {
        long number = 6000000000L + ThreadLocalRandom.current().nextLong(999999999L);
        return "+91-" + number;
    }

    public static String randomTitle() {
        return "FW Automated Event " + uniqueSuffix();
    }

    /** ISO-8601 timestamp N days in the future — always valid for eventDate fields. */
    public static String futureDate(int daysAhead) {
        return Instant.now().plus(daysAhead, ChronoUnit.DAYS).toString();
    }

    public static int randomInt(int minInclusive, int maxInclusive) {
        return ThreadLocalRandom.current().nextInt(minInclusive, maxInclusive + 1);
    }

    private static String uniqueSuffix() {
        return SEQUENCE.incrementAndGet() + "." + Thread.currentThread().threadId();
    }
}
