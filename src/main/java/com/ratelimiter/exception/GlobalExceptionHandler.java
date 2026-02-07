package com.ratelimiter.exception;

import com.ratelimiter.dto.RateLimitResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Duration;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<RateLimitResponse> handleRateLimitExceeded(RateLimitExceededException ex) {
        log.warn("Rate limit exceeded for key: {}, retry after: {}", ex.getKey(), ex.getRetryAfter());
        
        long retryAfterSeconds = ex.getRetryAfter() != null ? ex.getRetryAfter().getSeconds() : 0;
        
        RateLimitResponse response = RateLimitResponse.builder()
                .message(ex.getMessage())
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(retryAfterSeconds))
                .header("X-RateLimit-Limit", "exceeded")
                .body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<RateLimitResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred", ex);
        
        RateLimitResponse response = RateLimitResponse.builder()
                .message("An unexpected error occurred: " + ex.getMessage())
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(response);
    }
}
