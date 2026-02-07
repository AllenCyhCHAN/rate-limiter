package com.ratelimiter.exception;

import com.ratelimiter.dto.RateLimitResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void testHandleRateLimitExceeded() {
        RateLimitExceededException ex = new RateLimitExceededException("user123", Duration.ofSeconds(60));
        ResponseEntity<RateLimitResponse> response = handler.handleRateLimitExceeded(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("60");
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).contains("Rate limit exceeded");
    }

    @Test
    void testHandleRateLimitExceeded_NoRetryAfter() {
        RateLimitExceededException ex = new RateLimitExceededException("user123", null);
        ResponseEntity<RateLimitResponse> response = handler.handleRateLimitExceeded(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("0");
    }

    @Test
    void testHandleGenericException() {
        Exception ex = new RuntimeException("Test error");
        ResponseEntity<RateLimitResponse> response = handler.handleGenericException(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).contains("Test error");
    }
}
