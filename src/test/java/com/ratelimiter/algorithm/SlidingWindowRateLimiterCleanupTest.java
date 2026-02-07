package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class SlidingWindowRateLimiterCleanupTest {

    @Test
    void testOldRequestsExpire() throws InterruptedException {
        SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter(10, Duration.ofMillis(200));

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }
        assertThat(rateLimiter.tryAcquire("key1")).isFalse();

        Thread.sleep(250);

        assertThat(rateLimiter.tryAcquire("key1")).isTrue();
    }

    @Test
    void testPartialExpiry() throws InterruptedException {
        SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter(10, Duration.ofMillis(200));

        for (int i = 0; i < 5; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        Thread.sleep(250);

        for (int i = 0; i < 5; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        assertThat(rateLimiter.tryAcquire("key1")).isTrue();
    }

    @Test
    void testWindowResetInfo() {
        SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter(10, Duration.ofMillis(200));

        for (int i = 0; i < 10; i++) {
            rateLimiter.tryAcquire("key1");
        }

        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.getWindowResetAfter()).isNotNull();
    }
}
