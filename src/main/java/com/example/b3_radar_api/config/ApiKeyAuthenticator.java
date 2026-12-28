package com.example.b3_radar_api.config;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@EnableConfigurationProperties(ApiKeyProperties.class)
public class ApiKeyAuthenticator {

    private static final Logger log = LoggerFactory.getLogger(ApiKeyAuthenticator.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final boolean enabled;
    private final String headerName;
    private final boolean acceptBearer;
    private final Set<String> validKeyHashes;

    public ApiKeyAuthenticator(ApiKeyProperties props) {
        this.enabled = props.enabled();
        this.headerName = props.headerName();
        this.acceptBearer = props.acceptBearer();
        this.validKeyHashes = props.keys().stream()
                .peek(key -> {
                    if (key.length() < 16) {
                        log.warn("API key configurada com menos de 16 caracteres; use uma chave longa e aleatória");
                    }
                })
                .map(ApiKeyAuthenticator::hash)
                .collect(Collectors.toUnmodifiableSet());
        if (enabled && validKeyHashes.isEmpty()) {
            log.warn("Autenticação por API key ativada sem chaves válidas: todas as requisições a /api/** serão rejeitadas");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String headerName() {
        return headerName;
    }

    public String presentedKey(HttpServletRequest request) {
        String apiKey = request.getHeader(headerName);
        if (StringUtils.hasText(apiKey)) {
            return apiKey.trim();
        }
        if (acceptBearer) {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (StringUtils.hasText(authorization)
                    && authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
                String token = authorization.substring(BEARER_PREFIX.length()).trim();
                if (StringUtils.hasText(token)) {
                    return token;
                }
            }
        }
        return null;
    }

    public boolean isValid(String key) {
        if (!StringUtils.hasText(key)) {
            return false;
        }
        byte[] candidate = hash(key).getBytes(StandardCharsets.UTF_8);
        for (String validHash : validKeyHashes) {
            if (MessageDigest.isEqual(validHash.getBytes(StandardCharsets.UTF_8), candidate)) {
                return true;
            }
        }
        return false;
    }

    /** Identificador estável e sem segredos, usado como chave de rate limit e correlação. */
    public String clientIdentity(String key) {
        return "key:" + hash(key).substring(0, 16);
    }

    private static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível", e);
        }
    }
}
