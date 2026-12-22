package com.taimoor.secureapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code app.rate-limit.*} from application.properties. */
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
        int capacity,
        int refillPerMinute
) {
    public RateLimitProperties {
        if (capacity < 1) {
            throw new IllegalArgumentException("app.rate-limit.capacity must be at least 1");
        }
        if (refillPerMinute < 1) {
            throw new IllegalArgumentException("app.rate-limit.refill-per-minute must be at least 1");
        }
    }
}
