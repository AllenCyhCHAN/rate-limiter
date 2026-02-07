package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LeakyBucketRateLimiterTest {

    private LeakyBucketRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new LeakyBucketRateLimiter(10, 10, Duration.ofSeconds(60));
    }

    @Test
    void testTryAcquire_Success() {
        assertThat(rateLimiter.tryAcquire("key1")).isTrue();
    }

    @Test
    void testTryAcquire_ExceedsCapacity() {
        // Fill bucket to capacity
        for (int i = 0; i < 10; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }
        // Next request should fail
        assertThat(rateLimiter.tryAcquire("key1")).isFalse();
    }

    @Test
    void testTryAcquire_MultiplePermits() {
        assertThat(rateLimiter.tryAcquire("key1", 5)).isTrue();
        assertThat(rateLimiter.tryAcquire("key1", 5)).isTrue();
        assertThat(rateLimiter.tryAcquire("key1", 1)).isFalse();
    }

    @Test
    void testTryAcquire_InvalidPermits() {
        assertThatThrownBy(() -> rateLimiter.tryAcquire("key1", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void testGetRateLimitInfo_InitialState() {
        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.isAllowed()).isTrue();
        assertThat(info.getRemainingPermits()).isEqualTo(10);
    }

    @Test
    void testGetRateLimitInfo_AfterConsumption() {
        rateLimiter.tryAcquire("key1", 7);
        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.getRemainingPermits()).isEqualTo(3);
    }

    @Test
    void testGetRateLimitInfo_Exhausted() {
        rateLimiter.tryAcquire("key1", 10);
        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.isAllowed()).isFalse();
        assertThat(info.getRemainingPermits()).isEqualTo(0);
    }

    @Test
    void testMultipleKeys() {
        assertThat(rateLimiter.tryAcquire("key1", 10)).isTrue();
        assertThat(rateLimiter.tryAcquire("key2", 10)).isTrue();
        assertThat(rateLimiter.tryAcquire("key1")).isFalse();
        assertThat(rateLimiter.tryAcquire("key2")).isFalse();
    }

    @Test
    void testInvalidConstructor() {
        assertThatThrownBy(() -> new LeakyBucketRateLimiter(0, 10, Duration.ofSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LeakyBucketRateLimiter(10, 0, Duration.ofSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
