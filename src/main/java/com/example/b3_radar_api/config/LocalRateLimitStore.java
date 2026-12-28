package com.example.b3_radar_api.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.rate-limit", name = "backend", havingValue = "local", matchIfMissing = true)
@EnableConfigurationProperties(RateLimitProperties.class)
public class LocalRateLimitStore implements RateLimitStore {

    private static final long MAX_TRACKED_CLIENTS = 10_000;

    private final RateLimitProperties props;
    private final Cache<String, AtomicInteger> counters;

    public LocalRateLimitStore(RateLimitProperties props) {
        this.props = props;
        this.counters = Caffeine.newBuilder()
                .expireAfterWrite(props.window())
                .maximumSize(MAX_TRACKED_CLIENTS)
                .build();
    }

    @Override
    public Result tryAcquire(String identity, int maxRequests, Duration window) {
        AtomicInteger counter = counters.get(identity, key -> new AtomicInteger(0));
        int current = counter.incrementAndGet();
        int remaining = Math.max(0, maxRequests - current);
        return new Result(current <= maxRequests, remaining, Math.max(1, props.window().toSeconds()));
    }
}
