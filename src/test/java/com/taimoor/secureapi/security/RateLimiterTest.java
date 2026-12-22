package com.taimoor.secureapi.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

/** Unit tests for the token-bucket rate limiter. */
class RateLimiterTest {

    @Test
    void allowsUpToCapacityThenRejects() {
        RateLimiter limiter = new RateLimiter(3, 60, Clock.fixed(
                Instant.parse("2026-12-22T10:00:00Z"), ZoneId.of("UTC")));

        assertThat(limiter.tryConsume("key-1")).isTrue();
        assertThat(limiter.tryConsume("key-1")).isTrue();
        assertThat(limiter.tryConsume("key-1")).isTrue();
        assertThat(limiter.tryConsume("key-1")).isFalse();
    }

    @Test
    void bucketsAreIndependentPerKey() {
        RateLimiter limiter = new RateLimiter(1, 60, Clock.fixed(
                Instant.parse("2026-12-22T10:00:00Z"), ZoneId.of("UTC")));

        assertThat(limiter.tryConsume("key-a")).isTrue();
        assertThat(limiter.tryConsume("key-a")).isFalse();
        assertThat(limiter.tryConsume("key-b")).isTrue();
    }

    @Test
    void tokensRefillOverTime() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-22T10:00:00Z"));
        // 60 tokens per minute = 1 token per second.
        RateLimiter limiter = new RateLimiter(2, 60, clock);

        assertThat(limiter.tryConsume("key")).isTrue();
        assertThat(limiter.tryConsume("key")).isTrue();
        assertThat(limiter.tryConsume("key")).isFalse();

        clock.advance(Duration.ofSeconds(1));
        assertThat(limiter.tryConsume("key")).isTrue();
        assertThat(limiter.tryConsume("key")).isFalse();
    }

    @Test
    void secondsUntilRefillIsPositiveWhenEmpty() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-22T10:00:00Z"));
        RateLimiter limiter = new RateLimiter(1, 60, clock);

        assertThat(limiter.tryConsume("key")).isTrue();
        assertThat(limiter.secondsUntilRefill("key")).isEqualTo(1);
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThatThrownBy(() -> new RateLimiter(0, 60))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RateLimiter(10, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /** A clock whose time the test can move forward manually. */
    private static final class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant start) {
            this.instant = start;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
