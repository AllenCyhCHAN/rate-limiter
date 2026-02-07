package com.ratelimiter.algorithm;

import com.ratelimiter.dto.RateLimitResult;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
public class LeakyBucketRateLimiter implements RateLimiter {

    private final int capacity;
    private final long processingRate;
    private final Duration processingPeriod;
    private final ConcurrentHashMap<String, LeakyBucket> buckets = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public LeakyBucketRateLimiter(int capacity, long processingRate, Duration processingPeriod) {
        if (capacity <= 0 || processingRate <= 0) {
            throw new IllegalArgumentException("Capacity and processing rate must be positive");
        }
        this.capacity = capacity;
        this.processingRate = processingRate;
        this.processingPeriod = processingPeriod;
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

        LeakyBucket bucket = buckets.computeIfAbsent(key, k -> {
            LeakyBucket b = new LeakyBucket(capacity, processingRate, processingPeriod);
            scheduleProcessing(b, key);
            return b;
        });
        return bucket.tryAdd(permits);
    }

    @Override
    public void acquire(String key) throws InterruptedException {
        acquire(key, 1);
    }

    private void acquire(String key, int permits) throws InterruptedException {
        LeakyBucket bucket = buckets.computeIfAbsent(key, k -> {
            LeakyBucket b = new LeakyBucket(capacity, processingRate, processingPeriod);
            scheduleProcessing(b, key);
            return b;
        });

        while (!bucket.tryAdd(permits)) {
            Thread.sleep(10);
        }
    }

    @Override
    public RateLimitResult getRateLimitInfo(String key) {
        LeakyBucket bucket = buckets.get(key);
        if (bucket == null) {
            return RateLimitResult.builder()
                    .allowed(true)
                    .remainingPermits(capacity)
                    .totalPermits(capacity)
                    .build();
        }

        int current = bucket.getCurrentSize();
        int remaining = Math.max(0, capacity - current);
        Duration retryAfter = remaining == 0 ? bucket.getEstimatedWaitTime() : null;

        return RateLimitResult.builder()
                .allowed(remaining > 0)
                .remainingPermits(remaining)
                .totalPermits(capacity)
                .retryAfter(retryAfter)
                .build();
    }

    private void scheduleProcessing(LeakyBucket bucket, String key) {
        scheduler.scheduleAtFixedRate(
                () -> bucket.process(),
                processingPeriod.toMillis(),
                processingPeriod.toMillis(),
                TimeUnit.MILLISECONDS
        );
    }

    private static class LeakyBucket {
        private final BlockingQueue<Long> queue;
        private final int capacity;
        private final long processingRate;
        private final Duration processingPeriod;
        private final ReentrantLock lock = new ReentrantLock();
        private final AtomicLong totalProcessed = new AtomicLong(0);

        LeakyBucket(int capacity, long processingRate, Duration processingPeriod) {
            this.queue = new LinkedBlockingQueue<>(capacity);
            this.capacity = capacity;
            this.processingRate = processingRate;
            this.processingPeriod = processingPeriod;
        }

        boolean tryAdd(int permits) {
            lock.lock();
            try {
                if (queue.size() + permits <= capacity) {
                    long now = System.currentTimeMillis();
                    for (int i = 0; i < permits; i++) {
                        queue.offer(now);
                    }
                    return true;
                }
                return false;
            } finally {
                lock.unlock();
            }
        }

        void process() {
            lock.lock();
            try {
                int toProcess = (int) Math.min(processingRate, queue.size());
                for (int i = 0; i < toProcess; i++) {
                    queue.poll();
                    totalProcessed.incrementAndGet();
                }
            } finally {
                lock.unlock();
            }
        }

        int getCurrentSize() {
            lock.lock();
            try {
                return queue.size();
            } finally {
                lock.unlock();
            }
        }

        Duration getEstimatedWaitTime() {
            lock.lock();
            try {
                int currentSize = queue.size();
                if (currentSize == 0) {
                    return Duration.ZERO;
                }
                long periodsNeeded = (long) Math.ceil((double) currentSize / processingRate);
                long waitMillis = periodsNeeded * processingPeriod.toMillis();
                return Duration.ofMillis(waitMillis);
            } finally {
                lock.unlock();
            }
        }
    }
}
