package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class FixedWindowRateLimiterWindowResetTest {

    @Test
    void testWindowReset() throws InterruptedException {
        FixedWindowRateLimiter rateLimiter = new FixedWindowRateLimiter(10, Duration.ofMillis(200));

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }
        assertThat(rateLimiter.tryAcquire("key1")).isFalse();

        Thread.sleep(250);

        assertThat(rateLimiter.tryAcquire("key1")).isTrue();
    }

    @Test
    void testWindowResetInfo() throws InterruptedException {
        FixedWindowRateLimiter rateLimiter = new FixedWindowRateLimiter(10, Duration.ofMillis(200));

        for (int i = 0; i < 10; i++) {
            rateLimiter.tryAcquire("key1");
        }

        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.getWindowResetAfter()).isNotNull();
        assertThat(info.getWindowResetAfter().toMillis()).isGreaterThan(0);

        Thread.sleep(250);

        RateLimitResult infoAfterReset = rateLimiter.getRateLimitInfo("key1");
        assertThat(infoAfterReset.getRemainingPermits()).isEqualTo(10);
    }

    @Test
    void testBoundaryBurst() throws InterruptedException {
        FixedWindowRateLimiter rateLimiter = new FixedWindowRateLimiter(10, Duration.ofMillis(200));

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        Thread.sleep(210);

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        assertThat(rateLimiter.tryAcquire("key1")).isFalse();
    }
}
