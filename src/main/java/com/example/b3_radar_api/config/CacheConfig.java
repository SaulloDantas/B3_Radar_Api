package com.example.b3_radar_api.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
@EnableConfigurationProperties(CacheProperties.class)
public class CacheConfig {

    public static final String CACHE_COTACOES = "cotacoes";
    public static final String CACHE_HISTORICO = "historico";
    public static final String CACHE_DIVIDENDOS = "dividendos";
    public static final String CACHE_ATIVOS = "ativos";
    public static final String CACHE_SETORES = "setores";
    public static final String CACHE_TICKERS = "tickers";

    @Bean
    CacheManager cacheManager(CacheProperties props) {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                buildCache(CACHE_COTACOES, props.cotacoesTtl(), props.maxSize()),
                buildCache(CACHE_HISTORICO, props.historicoTtl(), props.maxSize()),
                buildCache(CACHE_DIVIDENDOS, props.dividendosTtl(), props.maxSize()),
                buildCache(CACHE_ATIVOS, props.ativosTtl(), props.maxSize()),
                buildCache(CACHE_SETORES, props.setoresTtl(), props.maxSize()),
                buildCache(CACHE_TICKERS, props.tickersTtl(), props.maxSize())));
        return manager;
    }

    private CaffeineCache buildCache(String name, Duration ttl, long maxSize) {
        return new CaffeineCache(
                name,
                Caffeine.newBuilder()
                        .expireAfterWrite(ttl)
                        .maximumSize(maxSize)
                        .build());
    }
}
