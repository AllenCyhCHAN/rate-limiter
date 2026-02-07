package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenBucketRateLimiterTest {

    private TokenBucketRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new TokenBucketRateLimiter(10, 10, Duration.ofSeconds(60));
    }

    @Test
    void testTryAcquire_Success() {
        assertThat(rateLimiter.tryAcquire("key1")).isTrue();
    }

    @Test
    void testTryAcquire_ExceedsCapacity() {
        // Consume all tokens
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
        assertThatThrownBy(() -> rateLimiter.tryAcquire("key1", -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void testTryAcquire_PermitsExceedCapacity() {
        assertThat(rateLimiter.tryAcquire("key1", 11)).isFalse();
    }

    @Test
    void testGetRateLimitInfo_InitialState() {
        RateLimitResult info = rateLimiter.getRateLimitInfo("key1");
        assertThat(info.isAllowed()).isTrue();
        assertThat(info.getRemainingPermits()).isEqualTo(10);
        assertThat(info.getTotalPermits()).isEqualTo(10);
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
        assertThat(info.getRetryAfter()).isNotNull();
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
        assertThatThrownBy(() -> new TokenBucketRateLimiter(0, 10, Duration.ofSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TokenBucketRateLimiter(10, 0, Duration.ofSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
