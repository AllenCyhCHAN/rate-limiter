package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
public class FixedWindowRateLimiter implements RateLimiter {

    private final long maxRequests;
    private final Duration windowSize;
    private final ConcurrentHashMap<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public FixedWindowRateLimiter(long maxRequests, Duration windowSize) {
        if (maxRequests <= 0) {
            throw new IllegalArgumentException("Max requests must be positive");
        }
        this.maxRequests = maxRequests;
        this.windowSize = windowSize;
    }

    @Override
    public boolean tryAcquire(String key) {
        return tryAcquire(key, 1);
    }

    @Override
    public boolean tryAcquire(String key, int permits) {
        if (permits <= 0) {
            throw new IllegalArgumentException("Permits must be positive");
        }
        if (permits > maxRequests) {
            return false;
        }

        WindowCounter counter = counters.computeIfAbsent(key, k -> new WindowCounter(windowSize));
        return counter.tryIncrement(permits);
    }

    @Override
    public void acquire(String key) throws InterruptedException {
        acquire(key, 1);
    }

    private void acquire(String key, int permits) throws InterruptedException {
        while (!tryAcquire(key, permits)) {
            WindowCounter counter = counters.get(key);
            if (counter != null) {
                Duration waitTime = counter.getTimeUntilReset();
                if (waitTime != null && !waitTime.isZero()) {
                    Thread.sleep(waitTime.toMillis());
                } else {
                    Thread.sleep(10);
                }
            } else {
                Thread.sleep(10);
            }
        }
    }

    @Override
    public RateLimitResult getRateLimitInfo(String key) {
        WindowCounter counter = counters.get(key);
        if (counter == null) {
            return RateLimitResult.builder()
                    .allowed(true)
                    .remainingPermits(maxRequests)
                    .totalPermits(maxRequests)
                    .build();
        }

        counter.resetIfNeeded();
        long current = counter.getCurrentCount();
        long remaining = Math.max(0, maxRequests - current);
        Duration retryAfter = remaining == 0 ? counter.getTimeUntilReset() : null;
        Duration windowReset = counter.getTimeUntilReset();

        return RateLimitResult.builder()
                .allowed(remaining > 0)
                .remainingPermits(remaining)
                .totalPermits(maxRequests)
                .retryAfter(retryAfter)
                .windowResetAfter(windowReset)
                .build();
    }

    private class WindowCounter {
        private final AtomicLong count;
        private final AtomicLong windowStartTime;
        private final Duration windowSize;
        private final ReentrantLock lock = new ReentrantLock();

        WindowCounter(Duration windowSize) {
            this.count = new AtomicLong(0);
            this.windowStartTime = new AtomicLong(System.currentTimeMillis());
            this.windowSize = windowSize;
        }

        boolean tryIncrement(long permits) {
            lock.lock();
            try {
                resetIfNeeded();
                long current = count.get();
                if (current + permits <= maxRequests) {
                    count.set(current + permits);
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }

        void resetIfNeeded() {
            long now = System.currentTimeMillis();
            long windowStart = windowStartTime.get();
            if (now - windowStart >= windowSize.toMillis()) {
                count.set(0);
                windowStartTime.set(now);
            }
        }

        long getCurrentCount() {
            lock.lock();
            try {
                resetIfNeeded();
                return count.get();
            } finally {
                lock.unlock();
            }
        }

        Duration getTimeUntilReset() {
            lock.lock();
            try {
                long now = System.currentTimeMillis();
                long windowStart = windowStartTime.get();
                long elapsed = now - windowStart;
                long remaining = windowSize.toMillis() - elapsed;
                return Duration.ofMillis(Math.max(0, remaining));
            } finally {
                lock.unlock();
            }
        }
    }
}
