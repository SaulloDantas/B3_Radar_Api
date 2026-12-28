package com.example.b3_radar_api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

class RedisRateLimitStoreTest {

    private final StringRedisTemplate redis = org.mockito.Mockito.mock(StringRedisTemplate.class);
    private final RateLimitProperties props = new RateLimitProperties(
            true, 3, Duration.ofMinutes(1), false, "redis", "b3-radar:rate-limit:", false);
    private final RedisRateLimitStore store = new RedisRateLimitStore(props, redis);

    @Test
    void deveUsarContadorDistribuidoComTtlDoRedisParaRetryAfter() {
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class)))
                .thenReturn(List.of(1L, 60L))
                .thenReturn(List.of(4L, 12L));

        RateLimitStore.Result permitido = store.tryAcquire("ip:10.0.0.1", 3, Duration.ofMinutes(1));
        RateLimitStore.Result bloqueado = store.tryAcquire("ip:10.0.0.1", 3, Duration.ofMinutes(1));

        assertThat(permitido.allowed()).isTrue();
        assertThat(permitido.remaining()).isEqualTo(2);
        assertThat(bloqueado.allowed()).isFalse();
        assertThat(bloqueado.remaining()).isZero();
        assertThat(bloqueado.retryAfterSeconds()).isEqualTo(12);
    }

    @Test
    void deveFalharFechadoQuandoRedisIndisponivel() {
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class)))
                .thenThrow(new RedisConnectionFailureException("Redis fora do ar"));

        assertThatThrownBy(() -> store.tryAcquire("ip:10.0.0.1", 3, Duration.ofMinutes(1)))
                .isInstanceOf(RateLimitStoreUnavailableException.class);
    }

    @Test
    void devePermitirQuandoFailOpenHabilitado() {
        RateLimitProperties failOpenProps = new RateLimitProperties(
                true, 3, Duration.ofMinutes(1), false, "redis", "b3-radar:rate-limit:", true);
        RedisRateLimitStore failOpenStore = new RedisRateLimitStore(failOpenProps, redis);
        when(redis.execute(any(RedisScript.class), anyList(), any(Object[].class)))
                .thenThrow(new RedisConnectionFailureException("Redis fora do ar"));

        RateLimitStore.Result result = failOpenStore.tryAcquire("ip:10.0.0.1", 3, Duration.ofMinutes(1));

        assertThat(result.allowed()).isTrue();
        assertThat(result.remaining()).isEqualTo(3);
    }
}
