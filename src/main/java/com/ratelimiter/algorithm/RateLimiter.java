package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;

public interface RateLimiter {
    boolean tryAcquire(String key);
    boolean tryAcquire(String key, int permits);
    void acquire(String key) throws InterruptedException;
    RateLimitResult getRateLimitInfo(String key);
}
