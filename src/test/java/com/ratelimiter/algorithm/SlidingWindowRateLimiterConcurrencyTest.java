package com.ratelimiter.algorithm;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SlidingWindowRateLimiterConcurrencyTest {

    @Test
    void testConcurrentAcquires() throws InterruptedException {
        SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter(100, Duration.ofSeconds(60));
        int threadCount = 10;
        int requestsPerThread = 15;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < requestsPerThread; j++) {
                        if (rateLimiter.tryAcquire("key1")) {
                            successCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(successCount.get() + failureCount.get()).isEqualTo(threadCount * requestsPerThread);
        assertThat(successCount.get()).isLessThanOrEqualTo(100);
    }

    @Test
    void testMultipleKeysConcurrent() throws InterruptedException {
        SlidingWindowRateLimiter rateLimiter = new SlidingWindowRateLimiter(50, Duration.ofSeconds(60));
        int threadCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger totalSuccess = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final String key = "key" + i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < 60; j++) {
                        if (rateLimiter.tryAcquire(key)) {
                            totalSuccess.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(totalSuccess.get()).isEqualTo(threadCount * 50);
    }
}
