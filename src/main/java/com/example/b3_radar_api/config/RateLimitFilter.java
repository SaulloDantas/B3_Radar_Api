package com.example.b3_radar_api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@EnableConfigurationProperties({RateLimitProperties.class, ApiKeyProperties.class})
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final RateLimitProperties props;
    private final RateLimitStore store;
    private final ApiKeyAuthenticator authenticator;

    @Autowired
    public RateLimitFilter(
            RateLimitProperties props,
            ObjectProvider<RateLimitStore> storeProvider,
            ObjectProvider<ApiKeyAuthenticator> authenticatorProvider,
            ApiKeyProperties apiKeyProperties) {
        this(props,
                storeProvider.getIfAvailable(() -> new LocalRateLimitStore(props)),
                authenticatorProvider.getIfAvailable(() -> new ApiKeyAuthenticator(apiKeyProperties)));
    }

    RateLimitFilter(RateLimitProperties props, RateLimitStore store, ApiKeyAuthenticator authenticator) {
        this.props = props;
        this.store = store;
        this.authenticator = authenticator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!props.enabled() || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return !path.startsWith("/api/") || path.equals("/api/status");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        RateLimitStore.Result result;
        try {
            result = store.tryAcquire(resolverIdentidade(request), props.maxRequests(), props.window());
        } catch (RateLimitStoreUnavailableException e) {
            log.error("Backend de rate limit indisponível", e);
            escreverErro(response, HttpStatus.SERVICE_UNAVAILABLE, "Serviço de rate limit indisponível. Tente novamente em instantes.");
            return;
        }

        response.setHeader("X-RateLimit-Limit", String.valueOf(props.maxRequests()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result.remaining()));

        if (!result.allowed()) {
            response.setHeader("Retry-After", String.valueOf(result.retryAfterSeconds()));
            escreverErro(
                    response,
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Limite de requisições excedido. Tente novamente em %d segundos."
                            .formatted(result.retryAfterSeconds()));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolverIdentidade(HttpServletRequest request) {
        if (authenticator.isEnabled()) {
            String apiKey = authenticator.presentedKey(request);
            if (authenticator.isValid(apiKey)) {
                return authenticator.clientIdentity(apiKey);
            }
        }
        return "ip:" + resolverIp(request);
    }

    private String resolverIp(HttpServletRequest request) {
        if (props.trustProxyHeaders()) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (StringUtils.hasText(forwarded)) {
                return forwarded.split(",")[0].trim();
            }
        }
        String remoteAddr = request.getRemoteAddr();
        return StringUtils.hasText(remoteAddr) ? remoteAddr : "unknown";
    }

    private void escreverErro(HttpServletResponse response, HttpStatus status, String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("""
                {"type":"about:blank","title":"%s","status":%d,"detail":"%s"}"""
                .formatted(status.getReasonPhrase(), status.value(), detail));
    }
}
