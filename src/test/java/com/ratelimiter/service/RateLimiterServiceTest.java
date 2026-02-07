package com.ratelimiter.service;

import com.ratelimiter.algorithm.RateLimiter;
import com.ratelimiter.algorithm.TokenBucketRateLimiter;
import com.ratelimiter.dto.RateLimitResult;
import com.ratelimiter.exception.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimiterServiceTest {

    private RateLimiterService service;
    private Map<String, RateLimiter> rateLimiters;

    @BeforeEach
    void setUp() {
        rateLimiters = new HashMap<>();
        rateLimiters.put("public", new TokenBucketRateLimiter(10, 10, Duration.ofSeconds(60)));
        rateLimiters.put("default", new TokenBucketRateLimiter(5, 5, Duration.ofSeconds(60)));
        service = new RateLimiterService(rateLimiters);
    }

    @Test
    void testTryAcquire_Success() {
        assertThat(service.tryAcquire("public", "user1")).isTrue();
    }

    @Test
    void testTryAcquire_ExceedsLimit() {
        // Consume all permits
        for (int i = 0; i < 10; i++) {
            assertThat(service.tryAcquire("public", "user1")).isTrue();
        }
        // Next request should fail
        assertThat(service.tryAcquire("public", "user1")).isFalse();
    }

    @Test
    void testAcquireOrThrow_Success() {
        service.acquireOrThrow("public", "user1");
        // Should not throw
    }

    @Test
    void testAcquireOrThrow_ThrowsException() {
        // Consume all permits
        for (int i = 0; i < 10; i++) {
            service.acquireOrThrow("public", "user1");
        }
        // Next request should throw
        assertThatThrownBy(() -> service.acquireOrThrow("public", "user1"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void testGetRateLimitInfo() {
        RateLimitResult info = service.getRateLimitInfo("public", "user1");
        assertThat(info).isNotNull();
        assertThat(info.getTotalPermits()).isEqualTo(10);
    }

    @Test
    void testGetRateLimitInfo_AfterConsumption() {
        service.tryAcquire("public", "user1");
        RateLimitResult info = service.getRateLimitInfo("public", "user1");
        assertThat(info.getRemainingPermits()).isLessThan(10);
    }

    @Test
    void testUnknownEndpoint_UsesDefault() {
        // Should use default rate limiter
        assertThat(service.tryAcquire("unknown", "user1")).isTrue();
    }

    @Test
    void testDifferentKeys() {
        assertThat(service.tryAcquire("public", "user1")).isTrue();
        assertThat(service.tryAcquire("public", "user2")).isTrue();
        // Both should have separate limits
        assertThat(service.getRateLimitInfo("public", "user1").getRemainingPermits())
                .isEqualTo(service.getRateLimitInfo("public", "user2").getRemainingPermits());
    }
}
