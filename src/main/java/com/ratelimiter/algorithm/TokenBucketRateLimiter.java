package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
public class TokenBucketRateLimiter implements RateLimiter {

    private final long capacity;
    private final long refillRate;
    private final Duration refillPeriod;
    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public TokenBucketRateLimiter(long capacity, long refillRate, Duration refillPeriod) {
        if (capacity <= 0 || refillRate <= 0) {
            throw new IllegalArgumentException("Capacity and refill rate must be positive");
        }
        this.capacity = capacity;
        this.refillRate = refillRate;
        this.refillPeriod = refillPeriod;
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
        if (permits > capacity) {
            return false;
        }

        TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(capacity));
        return bucket.tryConsume(permits, refillRate, refillPeriod);
    }

    @Override
    public void acquire(String key) throws InterruptedException {
        acquire(key, 1);
    }

    private void acquire(String key, int permits) throws InterruptedException {
        while (!tryAcquire(key, permits)) {
            TokenBucket bucket = buckets.get(key);
            if (bucket != null) {
                Duration waitTime = bucket.getTimeUntilNextRefill(refillRate, refillPeriod);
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
        TokenBucket bucket = buckets.get(key);
        if (bucket == null) {
            return RateLimitResult.builder()
                    .allowed(true)
                    .remainingPermits(capacity)
                    .totalPermits(capacity)
                    .build();
        }

        bucket.refillIfNeeded(refillRate, refillPeriod);
        long available = bucket.getAvailableTokens();
        Duration retryAfter = available == 0 ? bucket.getTimeUntilNextRefill(refillRate, refillPeriod) : null;

        return RateLimitResult.builder()
                .allowed(available > 0)
                .remainingPermits(available)
                .totalPermits(capacity)
                .retryAfter(retryAfter)
                .build();
    }

    private static class TokenBucket {
        private final AtomicLong tokens;
        private final AtomicLong lastRefillTime;
        private final ReentrantLock lock = new ReentrantLock();
        private final long capacity;

        TokenBucket(long capacity) {
            this.capacity = capacity;
            this.tokens = new AtomicLong(capacity);
            this.lastRefillTime = new AtomicLong(System.nanoTime());
        }

        boolean tryConsume(long requested, long refillRate, Duration refillPeriod) {
            lock.lock();
            try {
                refillIfNeeded(refillRate, refillPeriod);
                long current = tokens.get();
                if (current >= requested) {
                    tokens.set(current - requested);
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }

        void refillIfNeeded(long refillRate, Duration refillPeriod) {
            long now = System.nanoTime();
            long lastRefill = lastRefillTime.get();
            long elapsedNanos = now - lastRefill;
            long refillPeriodNanos = refillPeriod.toNanos();

            if (elapsedNanos >= refillPeriodNanos) {
                long refillCycles = elapsedNanos / refillPeriodNanos;
                long tokensToAdd = refillCycles * refillRate;
                long current = tokens.get();
                long newTokens = Math.min(capacity, current + tokensToAdd);
                tokens.set(newTokens);
                lastRefillTime.set(now - (elapsedNanos % refillPeriodNanos));
            }
        }

        long getAvailableTokens() {
            lock.lock();
            try {
                return tokens.get();
            } finally {
                lock.unlock();
            }
        }

        Duration getTimeUntilNextRefill(long refillRate, Duration refillPeriod) {
            lock.lock();
            try {
                long now = System.nanoTime();
                long lastRefill = lastRefillTime.get();
                long elapsedNanos = now - lastRefill;
                long refillPeriodNanos = refillPeriod.toNanos();
                long remainingNanos = refillPeriodNanos - (elapsedNanos % refillPeriodNanos);
                return Duration.ofNanos(remainingNanos);
            } finally {
                lock.unlock();
            }
        }
    }
}
