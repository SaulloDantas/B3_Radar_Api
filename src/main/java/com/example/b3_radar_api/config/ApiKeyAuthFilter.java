package com.example.b3_radar_api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@ConditionalOnProperty(prefix = "app.api-key", name = "enabled", havingValue = "true")
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
@EnableConfigurationProperties(ApiKeyProperties.class)
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    public static final String API_KEY_ID_ATTRIBUTE = "b3.radar.api.keyId";

    private final ApiKeyAuthenticator authenticator;

    @Autowired
    public ApiKeyAuthFilter(ObjectProvider<ApiKeyAuthenticator> authenticatorProvider, ApiKeyProperties properties) {
        this.authenticator = authenticatorProvider.getIfAvailable(() -> new ApiKeyAuthenticator(properties));
    }

    ApiKeyAuthFilter(ApiKeyAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return !path.startsWith("/api/") || path.equals("/api/status");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String presentedKey = authenticator.presentedKey(request);
        if (!authenticator.isValid(presentedKey)) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "ApiKey realm=\"b3-radar-api\"");
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("""
                    {"type":"about:blank","title":"Unauthorized","status":401,\
                    "detail":"API key ausente ou inválida. Envie o header %s ou Authorization: Bearer <key>."}"""
                    .formatted(authenticator.headerName()));
            return;
        }

        request.setAttribute(API_KEY_ID_ATTRIBUTE, authenticator.clientIdentity(presentedKey));
        filterChain.doFilter(request, response);
    }
}
