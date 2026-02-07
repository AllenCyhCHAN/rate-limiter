package com.ratelimiter.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimitProperties {

    private String defaultAlgorithm = "token-bucket";
    private Map<String, LimitConfig> limits = new HashMap<>();

    @Data
    public static class LimitConfig {
        private String algorithm;
        private Long capacity;
        private Long refillRate;
        private Duration refillPeriod;
        private Long maxRequests;
        private Duration windowSize;
        private Long processingRate;
        private Duration processingPeriod;
    }
}
