package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.LinkedList;
import java.util.Queue;

@Slf4j
public class SlidingWindowRateLimiter implements RateLimiter {

    private final long maxRequests;
    private final Duration windowSize;
    private final ConcurrentHashMap<String, RequestWindow> windows = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(long maxRequests, Duration windowSize) {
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

        RequestWindow window = windows.computeIfAbsent(key, k -> new RequestWindow(windowSize));
        return window.tryAcquire(permits);
    }

    @Override
    public void acquire(String key) throws InterruptedException {
        acquire(key, 1);
    }

    private void acquire(String key, int permits) throws InterruptedException {
        while (!tryAcquire(key, permits)) {
            RequestWindow window = windows.get(key);
            if (window != null) {
                Duration waitTime = window.getTimeUntilNextAvailable();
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
        RequestWindow window = windows.get(key);
        if (window == null) {
            return RateLimitResult.builder()
                    .allowed(true)
                    .remainingPermits(maxRequests)
                    .totalPermits(maxRequests)
                    .build();
        }

        window.cleanup();
        long currentRequests = window.getCurrentRequestCount();
        long remaining = Math.max(0, maxRequests - currentRequests);
        Duration retryAfter = remaining == 0 ? window.getTimeUntilNextAvailable() : null;
        Duration windowReset = window.getTimeUntilWindowReset();

        return RateLimitResult.builder()
                .allowed(remaining > 0)
                .remainingPermits(remaining)
                .totalPermits(maxRequests)
                .retryAfter(retryAfter)
                .windowResetAfter(windowReset)
                .build();
    }

    private class RequestWindow {
        private final Queue<Long> requestTimestamps;
        private final Duration windowSize;
        private final ReentrantLock lock = new ReentrantLock();

        RequestWindow(Duration windowSize) {
            this.requestTimestamps = new LinkedList<>();
            this.windowSize = windowSize;
        }

        boolean tryAcquire(int permits) {
            lock.lock();
            try {
                cleanup();
                if (requestTimestamps.size() + permits <= maxRequests) {
                    long now = System.currentTimeMillis();
                    for (int i = 0; i < permits; i++) {
                        requestTimestamps.offer(now);
                    }
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }

        void cleanup() {
            long now = System.currentTimeMillis();
            long windowStart = now - windowSize.toMillis();
            while (!requestTimestamps.isEmpty() && requestTimestamps.peek() < windowStart) {
                requestTimestamps.poll();
            }
        }

        long getCurrentRequestCount() {
            lock.lock();
            try {
                cleanup();
                return requestTimestamps.size();
            } finally {
                lock.unlock();
            }
        }

        Duration getTimeUntilNextAvailable() {
            lock.lock();
            try {
                cleanup();
                if (requestTimestamps.size() < maxRequests) {
                    return Duration.ZERO;
                }
                Long oldestRequest = requestTimestamps.peek();
                if (oldestRequest == null) {
                    return Duration.ZERO;
                }
                long now = System.currentTimeMillis();
                long windowStart = now - windowSize.toMillis();
                long timeUntilOldestExpires = oldestRequest + windowSize.toMillis() - now;
                return Duration.ofMillis(Math.max(0, timeUntilOldestExpires));
            } finally {
                lock.unlock();
            }
        }

        Duration getTimeUntilWindowReset() {
            lock.lock();
            try {
                if (requestTimestamps.isEmpty()) {
                    return Duration.ZERO;
                }
                Long oldestRequest = requestTimestamps.peek();
                if (oldestRequest == null) {
                    return Duration.ZERO;
                }
                long now = System.currentTimeMillis();
                long timeUntilReset = oldestRequest + windowSize.toMillis() - now;
                return Duration.ofMillis(Math.max(0, timeUntilReset));
            } finally {
                lock.unlock();
            }
        }

    }
}
