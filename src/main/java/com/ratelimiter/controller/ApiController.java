package com.ratelimiter.controller;

import com.ratelimiter.dto.RateLimitResponse;
import com.ratelimiter.dto.RateLimitResult;
import com.ratelimiter.service.RateLimiterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {

    private final RateLimiterService rateLimiterService;

    @GetMapping("/public")
    public ResponseEntity<RateLimitResponse> publicEndpoint(HttpServletRequest request) {
        String key = extractKey(request);
        rateLimiterService.acquireOrThrow("public", key);

        RateLimitResponse response = RateLimitResponse.builder()
                .message("Public endpoint accessed successfully")
                .rateLimitInfo(rateLimiterService.getRateLimitInfo("public", key))
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/premium")
    public ResponseEntity<RateLimitResponse> premiumEndpoint(HttpServletRequest request) {
        String key = extractKey(request);
        rateLimiterService.acquireOrThrow("premium", key);

        RateLimitResponse response = RateLimitResponse.builder()
                .message("Premium endpoint accessed successfully")
                .rateLimitInfo(rateLimiterService.getRateLimitInfo("premium", key))
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/admin")
    public ResponseEntity<RateLimitResponse> adminEndpoint(HttpServletRequest request) {
        String key = extractKey(request);
        rateLimiterService.acquireOrThrow("admin", key);

        RateLimitResponse response = RateLimitResponse.builder()
                .message("Admin endpoint accessed successfully")
                .rateLimitInfo(rateLimiterService.getRateLimitInfo("admin", key))
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/status")
    public ResponseEntity<RateLimitResponse> statusEndpoint(
            @RequestParam(defaultValue = "public") String endpoint,
            HttpServletRequest request) {
        String key = extractKey(request);
        RateLimitResult info = rateLimiterService.getRateLimitInfo(endpoint, key);

        RateLimitResponse response = RateLimitResponse.builder()
                .message("Rate limit status for endpoint: " + endpoint)
                .rateLimitInfo(info)
                .timestamp(System.currentTimeMillis())
                .build();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    private String extractKey(HttpServletRequest request) {
        String userId = request.getHeader("X-User-Id");
        if (userId != null && !userId.isEmpty()) {
            return userId;
        }

        String ipAddress = request.getRemoteAddr();
        if (ipAddress == null || ipAddress.isEmpty()) {
            ipAddress = "unknown";
        }

        return ipAddress;
    }
}
