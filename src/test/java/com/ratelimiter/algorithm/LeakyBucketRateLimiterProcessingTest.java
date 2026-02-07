package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class LeakyBucketRateLimiterProcessingTest {

    @Test
    void testProcessingDrainsQueue() throws InterruptedException {
        LeakyBucketRateLimiter rateLimiter = new LeakyBucketRateLimiter(10, 5, Duration.ofMillis(100));

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }
        assertThat(rateLimiter.tryAcquire("key1")).isFalse();

        Thread.sleep(250);

        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.getRemainingPermits()).isGreaterThan(0);
    }

    @Test
    void testProcessingRate() throws InterruptedException {
        LeakyBucketRateLimiter rateLimiter = new LeakyBucketRateLimiter(20, 10, Duration.ofMillis(100));

        for (int i = 0; i < 20; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        Thread.sleep(250);

        int acquired = 0;
        for (int i = 0; i < 30; i++) {
            if (rateLimiter.tryAcquire("key1")) {
                acquired++;
            }
        }

        assertThat(acquired).isGreaterThan(0);
    }

    @Test
    void testEstimatedWaitTime() {
        LeakyBucketRateLimiter rateLimiter = new LeakyBucketRateLimiter(10, 5, Duration.ofMillis(100));

        for (int i = 0; i < 10; i++) {
            rateLimiter.tryAcquire("key1");
        }

        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.getRetryAfter()).isNotNull();
        assertThat(info.getRetryAfter().toMillis()).isGreaterThan(0);
    }
}
