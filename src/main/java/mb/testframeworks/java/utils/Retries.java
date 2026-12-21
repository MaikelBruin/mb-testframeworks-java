package mb.testframeworks.java.utils;

import lombok.SneakyThrows;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;

/**
 * Retries calls to shared demo services (such as the public petstore) that fail now and then.
 */
public final class Retries {
    private static final Logger log = LoggerFactory.getLogger(Retries.class);
    private static final int MAX_RETRIES = 5;
    private static final long RETRY_DELAY_MS = 2000;

    private Retries() {
    }

    /** Runs the call, and retries it a few times when it throws, before rethrowing the last exception. */
    @SneakyThrows
    public static <T> T withRetries(String description, Callable<T> call) {
        Exception lastException = null;
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return call.call();
            } catch (Exception e) {
                lastException = e;
                log.warn("{} failed (attempt {}/{}), retrying in {} ms...", description, attempt, MAX_RETRIES, RETRY_DELAY_MS, e);
                Thread.sleep(RETRY_DELAY_MS);
            }
        }
        throw lastException;
    }
}
