package com.ratelimiter.config;

import com.ratelimiter.algorithm.*;
import com.ratelimiter.service.RateLimiterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimiterConfig {

    private final RateLimitProperties properties;

    @Bean
    public RateLimiterService rateLimiterService() {
        Map<String, RateLimiter> rateLimiters = new HashMap<>();

        properties.getLimits().forEach((endpoint, config) -> {
            RateLimiter rateLimiter = createRateLimiter(config);
            rateLimiters.put(endpoint, rateLimiter);
            log.info("Created rate limiter for endpoint '{}' with algorithm '{}'", endpoint, config.getAlgorithm());
        });

        if (!rateLimiters.containsKey("default")) {
            RateLimitProperties.LimitConfig defaultConfig = new RateLimitProperties.LimitConfig();
            defaultConfig.setAlgorithm(properties.getDefaultAlgorithm());
            defaultConfig.setCapacity(10L);
            defaultConfig.setRefillRate(10L);
            defaultConfig.setRefillPeriod(Duration.ofSeconds(60));
            rateLimiters.put("default", createRateLimiter(defaultConfig));
            log.info("Created default rate limiter with algorithm '{}'", properties.getDefaultAlgorithm());
        }

        return new RateLimiterService(rateLimiters);
    }

    private RateLimiter createRateLimiter(RateLimitProperties.LimitConfig config) {
        String algorithm = config.getAlgorithm() != null ? config.getAlgorithm() : properties.getDefaultAlgorithm();

        return switch (algorithm.toLowerCase()) {
            case "token-bucket" -> {
                long capacity = config.getCapacity() != null ? config.getCapacity() : 10;
                long refillRate = config.getRefillRate() != null ? config.getRefillRate() : 10;
                Duration refillPeriod = config.getRefillPeriod() != null ? config.getRefillPeriod() : Duration.ofSeconds(60);
                yield new TokenBucketRateLimiter(capacity, refillRate, refillPeriod);
            }
            case "sliding-window" -> {
                long maxRequests = config.getMaxRequests() != null ? config.getMaxRequests() : 100;
                Duration windowSize = config.getWindowSize() != null ? config.getWindowSize() : Duration.ofSeconds(60);
                yield new SlidingWindowRateLimiter(maxRequests, windowSize);
            }
            case "fixed-window" -> {
                long maxRequests = config.getMaxRequests() != null ? config.getMaxRequests() : 100;
                Duration windowSize = config.getWindowSize() != null ? config.getWindowSize() : Duration.ofSeconds(60);
                yield new FixedWindowRateLimiter(maxRequests, windowSize);
            }
            case "leaky-bucket" -> {
                int capacity = config.getCapacity() != null ? config.getCapacity().intValue() : 10;
                long processingRate = config.getProcessingRate() != null ? config.getProcessingRate() : 10;
                Duration processingPeriod = config.getProcessingPeriod() != null ? config.getProcessingPeriod() : Duration.ofSeconds(60);
                yield new LeakyBucketRateLimiter(capacity, processingRate, processingPeriod);
            }
            default -> throw new IllegalArgumentException("Unknown rate limiting algorithm: " + algorithm);
        };
    }
}
