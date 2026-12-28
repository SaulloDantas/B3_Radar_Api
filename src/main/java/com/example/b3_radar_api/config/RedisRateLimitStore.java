package com.example.b3_radar_api.config;

import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/**
 * Rate limit distribuído com janela fixa atômica via Redis (INCR + EXPIRE no primeiro acesso).
 * Compartilha contadores entre réplicas da aplicação atrás de um mesmo gateway.
 */
@Component
@ConditionalOnProperty(prefix = "app.rate-limit", name = "backend", havingValue = "redis")
@EnableConfigurationProperties(RateLimitProperties.class)
public class RedisRateLimitStore implements RateLimitStore {

    private static final Logger log = LoggerFactory.getLogger(RedisRateLimitStore.class);

    private static final DefaultRedisScript<List> INCREMENT_AND_TTL = new DefaultRedisScript<>("""
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            local ttl = redis.call('TTL', KEYS[1])
            return {current, ttl}
            """, List.class);

    private final RateLimitProperties props;
    private final StringRedisTemplate redis;

    public RedisRateLimitStore(RateLimitProperties props, StringRedisTemplate redis) {
        this.props = props;
        this.redis = redis;
    }

    @Override
    public Result tryAcquire(String identity, int maxRequests, Duration window) {
        long windowSeconds = Math.max(1, window.toSeconds());
        String key = props.redisKeyPrefix() + identity;
        try {
            List<?> result = redis.execute(INCREMENT_AND_TTL, List.of(key), String.valueOf(windowSeconds));
            if (result == null || result.size() < 2) {
                throw new IllegalStateException("Resposta inesperada do script de rate limit no Redis");
            }
            long current = asLong(result.get(0));
            long ttl = asLong(result.get(1));
            boolean allowed = current <= maxRequests;
            int remaining = (int) Math.max(0, maxRequests - current);
            long retryAfterSeconds = Math.max(1, ttl > 0 ? ttl : windowSeconds);
            return new Result(allowed, remaining, retryAfterSeconds);
        } catch (DataAccessException e) {
            if (props.redisFailOpen()) {
                log.warn("Redis indisponível; permitindo requisição por configuração (fail-open)", e);
                return new Result(true, maxRequests, 0);
            }
            throw new RateLimitStoreUnavailableException("Redis indisponível para o rate limit distribuído", e);
        }
    }

    private static long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }
}
