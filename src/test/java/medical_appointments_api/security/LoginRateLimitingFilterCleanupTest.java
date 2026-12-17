package medical_appointments_api.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Without eviction, LoginRateLimitingFilter's in-memory map gains one entry per distinct
 * (IP, email) pair ever seen and never shrinks for the life of the process. This proves
 * evictStaleWindows() actually reclaims entries once their window has fully lapsed, and leaves
 * still-active ones alone. Uses the package-private (ObjectMapper, capacity, windowMinutes,
 * LongSupplier) constructor to drive a fake clock deterministically instead of sleeping on the
 * real one.
 */
class LoginRateLimitingFilterCleanupTest {

    @Test
    void aWindowIsEvictedOnceItsPeriodHasFullyLapsed() {
        long[] currentTimeMillis = {0L};
        LoginRateLimitingFilter filter =
                new LoginRateLimitingFilter(null, 5, 1, () -> currentTimeMillis[0]);

        filter.tryConsume("1.2.3.4|someone@rbac.test");
        assertThat(filter.trackedKeyCount()).isEqualTo(1);

        currentTimeMillis[0] += 61_000; // 1 minute window + 1s, fully lapsed
        filter.evictStaleWindows();

        assertThat(filter.trackedKeyCount()).isZero();
    }

    @Test
    void aWindowStillWithinItsPeriodIsNotEvicted() {
        long[] currentTimeMillis = {0L};
        LoginRateLimitingFilter filter =
                new LoginRateLimitingFilter(null, 5, 1, () -> currentTimeMillis[0]);

        filter.tryConsume("1.2.3.4|someone@rbac.test");
        currentTimeMillis[0] += 30_000; // still inside the 1-minute window
        filter.evictStaleWindows();

        assertThat(filter.trackedKeyCount()).isEqualTo(1);
    }

    @Test
    void onlyStaleKeysAreEvictedActiveOnesSurvive() {
        long[] currentTimeMillis = {0L};
        LoginRateLimitingFilter filter =
                new LoginRateLimitingFilter(null, 5, 1, () -> currentTimeMillis[0]);

        filter.tryConsume("1.1.1.1|old@rbac.test");
        currentTimeMillis[0] += 61_000;
        filter.tryConsume("2.2.2.2|fresh@rbac.test"); // starts its own window at the new time

        filter.evictStaleWindows();

        assertThat(filter.trackedKeyCount()).isEqualTo(1);
    }
}
