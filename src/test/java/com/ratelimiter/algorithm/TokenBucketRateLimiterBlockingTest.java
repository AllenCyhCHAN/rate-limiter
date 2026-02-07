package com.ratelimiter.algorithm;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class TokenBucketRateLimiterBlockingTest {

    @Test
    void testAcquire_BlocksUntilAvailable() throws InterruptedException {
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(5, 5, Duration.ofMillis(200));

        for (int i = 0; i < 5; i++) {
            assertThat(rateLimiter.tryAcquire("key1")).isTrue();
        }

        AtomicBoolean acquired = new AtomicBoolean(false);
        CountDownLatch latch = new CountDownLatch(1);

        Thread thread = new Thread(() -> {
            try {
                rateLimiter.acquire("key1");
                acquired.set(true);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        });

        thread.start();

        Thread.sleep(250);

        assertThat(latch.await(1, TimeUnit.SECONDS)).isTrue();
        assertThat(acquired.get()).isTrue();
    }

    @Test
    void testAcquire_Interrupted() throws InterruptedException {
        TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(1, 1, Duration.ofSeconds(60));

        rateLimiter.tryAcquire("key1");

        AtomicBoolean interrupted = new AtomicBoolean(false);
        Thread thread = new Thread(() -> {
            try {
                rateLimiter.acquire("key1");
            } catch (InterruptedException e) {
                interrupted.set(true);
            }
        });

        thread.start();
        Thread.sleep(100);
        thread.interrupt();
        Thread.sleep(100);

        assertThat(interrupted.get()).isTrue();
    }
}
