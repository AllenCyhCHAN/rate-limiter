package com.ratelimiter.exception;

import lombok.Getter;

import java.time.Duration;

@Getter
public class RateLimitExceededException extends RuntimeException {
    private final String key;
    private final Duration retryAfter;

    public RateLimitExceededException(String key, Duration retryAfter) {
        super("Rate limit exceeded for key: " + key);
        this.key = key;
        this.retryAfter = retryAfter;
    }

    public RateLimitExceededException(String key, Duration retryAfter, String message) {
        super(message);
        this.key = key;
        this.retryAfter = retryAfter;
    }
}
