package com.taimoor.secureapi.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory token-bucket rate limiter, one bucket per API key.
 *
 * <p>Each bucket holds {@code capacity} tokens and refills at a steady rate
 * ({@code refillPerMinute} tokens per minute). A request costs one token;
 * when the bucket is empty the request is rejected until tokens refill.
 * This is deliberately dependency-free — for a multi-instance deployment,
 * swap this class for a Redis-backed limiter (e.g. Bucket4j) behind the
 * same {@link #tryConsume(String)} contract.
 */
public class RateLimiter {

    private final int capacity;
    private final double tokensPerSecond;
    private final Clock clock;
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public RateLimiter(int capacity, int refillPerMinute) {
        this(capacity, refillPerMinute, Clock.systemUTC());
    }

    RateLimiter(int capacity, int refillPerMinute, Clock clock) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        if (refillPerMinute < 1) {
            throw new IllegalArgumentException("refillPerMinute must be at least 1");
        }
        this.capacity = capacity;
        this.tokensPerSecond = refillPerMinute / 60.0;
        this.clock = clock;
    }

    /** Tries to spend one token for {@code key}. Returns {@code false} when the bucket is empty. */
    public boolean tryConsume(String key) {
        return buckets.computeIfAbsent(key, k -> new TokenBucket()).tryConsume();
    }

    /** Seconds until at least one token refills, for the {@code Retry-After} header. */
    public long secondsUntilRefill(String key) {
        TokenBucket bucket = buckets.get(key);
        return bucket == null ? 0 : bucket.secondsUntilRefill();
    }

    private class TokenBucket {
        private double tokens = capacity;
        private Instant lastRefill = clock.instant();

        synchronized boolean tryConsume() {
            refill();
            if (tokens < 1) {
                return false;
            }
            tokens -= 1;
            return true;
        }

        synchronized long secondsUntilRefill() {
            refill();
            if (tokens >= 1) {
                return 0;
            }
            return (long) Math.ceil((1 - tokens) / tokensPerSecond);
        }

        private void refill() {
            Instant now = clock.instant();
            double elapsedSeconds = Duration.between(lastRefill, now).toMillis() / 1000.0;
            if (elapsedSeconds > 0) {
                tokens = Math.min(capacity, tokens + elapsedSeconds * tokensPerSecond);
                lastRefill = now;
            }
        }
    }
}
