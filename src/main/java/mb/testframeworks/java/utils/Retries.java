package mb.testframeworks.java.utils;

import lombok.SneakyThrows;

import java.util.concurrent.Callable;
import lombok.extern.slf4j.Slf4j;

/**
 * Retries calls to services that fail now and then, such as the public petstore (PETSTORE_BASE_URL).
 */
@Slf4j
public final class Retries {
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
