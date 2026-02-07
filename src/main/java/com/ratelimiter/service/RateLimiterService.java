package com.ratelimiter.service;

import com.ratelimiter.algorithm.RateLimiter;
import com.ratelimiter.dto.RateLimitResult;
import com.ratelimiter.exception.RateLimitExceededException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class RateLimiterService {

    private final Map<String, RateLimiter> rateLimiters;

    public RateLimiterService(Map<String, RateLimiter> rateLimiters) {
        this.rateLimiters = new ConcurrentHashMap<>(rateLimiters);
    }

    public boolean tryAcquire(String endpoint, String key) {
        RateLimiter rateLimiter = getRateLimiter(endpoint);
        String safeKey = key != null ? key : "null";
        return rateLimiter.tryAcquire(safeKey);
    }

    public void acquireOrThrow(String endpoint, String key) {
        RateLimiter rateLimiter = getRateLimiter(endpoint);
        String safeKey = key != null ? key : "null";
        if (!rateLimiter.tryAcquire(safeKey)) {
            RateLimitResult info = rateLimiter.getRateLimitInfo(safeKey);
            throw new RateLimitExceededException(safeKey, info.getRetryAfter());
        }
    }

    public RateLimitResult getRateLimitInfo(String endpoint, String key) {
        RateLimiter rateLimiter = getRateLimiter(endpoint);
        String safeKey = key != null ? key : "null";
        return rateLimiter.getRateLimitInfo(safeKey);
    }

    private RateLimiter getRateLimiter(String endpoint) {
        RateLimiter rateLimiter = rateLimiters.get(endpoint);
        if (rateLimiter == null) {
            log.warn("No rate limiter found for endpoint: {}, using default", endpoint);
            rateLimiter = rateLimiters.get("default");
            if (rateLimiter == null) {
                throw new IllegalStateException("No rate limiter configured for endpoint: " + endpoint);
            }
        }
        return rateLimiter;
    }
}
