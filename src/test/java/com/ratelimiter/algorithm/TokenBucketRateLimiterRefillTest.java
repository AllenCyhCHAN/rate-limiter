package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TokenBucketRateLimiterRefillTest {

    @Test
    void testTokenRefill() throws InterruptedException {
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(10, 10, Duration.ofMillis(100));

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }
        assertThat(rateLimiter.tryAcquire("key1")).isFalse();

        Thread.sleep(150);

        assertThat(rateLimiter.tryAcquire("key1")).isTrue();
    }

    @Test
    void testPartialRefill() throws InterruptedException {
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(10, 5, Duration.ofMillis(100));

        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        Thread.sleep(150);

        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.getRemainingPermits()).isGreaterThan(0);
        assertThat(info.getRemainingPermits()).isLessThanOrEqualTo(5);
    }

    @Test
    void testRefillRate() throws InterruptedException {
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(20, 10, Duration.ofMillis(100));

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

        assertThat(acquired).isGreaterThanOrEqualTo(20);
        assertThat(acquired).isLessThanOrEqualTo(25);
    }
}
