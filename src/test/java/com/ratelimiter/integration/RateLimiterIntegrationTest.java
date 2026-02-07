package com.ratelimiter.integration;

import com.ratelimiter.dto.RateLimitResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RateLimiterIntegrationTest {

    @LocalServerPort
    private int port;

    private TestRestTemplate restTemplate = new TestRestTemplate();

    private ResponseEntity<RateLimitResponse> makeRequest(String endpoint, String userId) {
        String url = "http://localhost:" + port + endpoint;
        HttpHeaders headers = new HttpHeaders();
        if (userId != null) {
            headers.add("X-User-Id", userId);
        }
        HttpEntity<String> entity = new HttpEntity<>(headers);
        return restTemplate.exchange(url, HttpMethod.GET, entity, RateLimitResponse.class);
    }

    @Test
    void testPublicEndpoint() {
        ResponseEntity<RateLimitResponse> response = makeRequest("/api/public", "test-user-1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).contains("Public endpoint");
    }

    @Test
    void testRateLimitExceeded() {
        for (int i = 0; i < 10; i++) {
            ResponseEntity<RateLimitResponse> response = makeRequest("/api/public", "test-user-2");
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        }

        ResponseEntity<RateLimitResponse> response = makeRequest("/api/public", "test-user-2");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void testStatusEndpoint() {
        String url = "http://localhost:" + port + "/api/status?endpoint=public";
        HttpHeaders headers = new HttpHeaders();
        headers.add("X-User-Id", "test-user-3");
        HttpEntity<String> entity = new HttpEntity<>(headers);
        ResponseEntity<RateLimitResponse> response = restTemplate.exchange(url, HttpMethod.GET, entity, RateLimitResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getRateLimitInfo()).isNotNull();
    }

    @Test
    void testHealthEndpoint() {
        String url = "http://localhost:" + port + "/api/health";
        ResponseEntity<Map> response = restTemplate.getForEntity(url, Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().get("status")).isEqualTo("UP");
    }
}
