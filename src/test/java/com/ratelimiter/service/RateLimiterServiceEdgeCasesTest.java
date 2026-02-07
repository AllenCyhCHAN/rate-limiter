package com.ratelimiter.service;

import com.ratelimiter.algorithm.RateLimiter;
import com.ratelimiter.algorithm.TokenBucketRateLimiter;
import com.ratelimiter.exception.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimiterServiceEdgeCasesTest {

    private RateLimiterService service;

    @BeforeEach
    void setUp() {
        Map<String, RateLimiter> rateLimiters = new HashMap<>();
        rateLimiters.put("public", new TokenBucketRateLimiter(10, 10, Duration.ofSeconds(60)));
        service = new RateLimiterService(rateLimiters);
    }

    @Test
    void testUnknownEndpoint_ThrowsException() {
        assertThatThrownBy(() -> service.tryAcquire("unknown", "user1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No rate limiter configured");
    }

    @Test
    void testNullKey() {
        assertThat(service.tryAcquire("public", null)).isTrue();
    }

    @Test
    void testEmptyKey() {
        assertThat(service.tryAcquire("public", "")).isTrue();
    }

    @Test
    void testAcquireOrThrow_WithException() {
        for (int i = 0; i < 10; i++) {
            service.acquireOrThrow("public", "user1");
        }

        assertThatThrownBy(() -> service.acquireOrThrow("public", "user1"))
                .isInstanceOf(RateLimitExceededException.class);
    }

    @Test
    void testGetRateLimitInfo_UnknownEndpoint() {
        assertThatThrownBy(() -> service.getRateLimitInfo("unknown", "user1"))
                .isInstanceOf(IllegalStateException.class);
    }
}
