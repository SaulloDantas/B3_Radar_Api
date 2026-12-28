package com.example.b3_radar_api.config;

import java.time.Duration;

/** Backend de contagem do rate limit (local em memória ou distribuído via Redis). */
public interface RateLimitStore {

    Result tryAcquire(String identity, int maxRequests, Duration window);

    record Result(boolean allowed, int remaining, long retryAfterSeconds) {
    }
}
