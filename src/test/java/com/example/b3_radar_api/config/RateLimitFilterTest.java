package com.example.b3_radar_api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {

    private static final ApiKeyAuthenticator AUTH_SEM_API_KEY =
            new ApiKeyAuthenticator(new ApiKeyProperties(false, List.of(), "X-API-Key", true));

    @Test
    void deveBloquearRequisicoesAcimaDoLimitePorIp() throws Exception {
        RateLimitProperties props = props(2, Duration.ofMinutes(1), false);
        RateLimitFilter filter = new RateLimitFilter(props, new LocalRateLimitStore(props), AUTH_SEM_API_KEY);

        MockHttpServletResponse r1 = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null, null);
        MockHttpServletResponse r2 = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null, null);
        MockHttpServletResponse r3 = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null, null);
        MockHttpServletResponse outroIp = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.2", null, null);

        assertThat(r1.getStatus()).isEqualTo(200);
        assertThat(r1.getHeader("X-RateLimit-Remaining")).isEqualTo("1");
        assertThat(r2.getStatus()).isEqualTo(200);
        assertThat(r2.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
        assertThat(r3.getStatus()).isEqualTo(429);
        assertThat(r3.getHeader("Retry-After")).isEqualTo("60");
        assertThat(r3.getContentAsString()).contains("Limite de requisições excedido");
        assertThat(outroIp.getStatus()).isEqualTo(200);
    }

    @Test
    void deveIgnorarStatusOptionsEDocumentacao() throws Exception {
        RateLimitProperties props = props(1, Duration.ofMinutes(1), false);
        RateLimitFilter filter = new RateLimitFilter(props, new LocalRateLimitStore(props), AUTH_SEM_API_KEY);

        assertThat(executar(filter, "GET", "/api/status", "10.0.0.1", null, null).getStatus()).isEqualTo(200);
        assertThat(executar(filter, "GET", "/api/status", "10.0.0.1", null, null).getStatus()).isEqualTo(200);
        assertThat(executar(filter, "OPTIONS", "/api/cotacoes/PETR4", "10.0.0.1", null, null).getStatus())
                .isEqualTo(200);
        assertThat(executar(filter, "GET", "/swagger-ui.html", "10.0.0.1", null, null).getStatus()).isEqualTo(200);
    }

    @Test
    void deveRespeitarXForwardedForApenasQuandoHabilitado() throws Exception {
        RateLimitProperties propsSemProxy = props(1, Duration.ofMinutes(1), false);
        RateLimitFilter filterSemProxy =
                new RateLimitFilter(propsSemProxy, new LocalRateLimitStore(propsSemProxy), AUTH_SEM_API_KEY);
        executar(filterSemProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.1", null);
        assertThat(executar(filterSemProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.2", null)
                        .getStatus())
                .isEqualTo(429);

        RateLimitProperties propsComProxy = props(1, Duration.ofMinutes(1), true);
        RateLimitFilter filterComProxy =
                new RateLimitFilter(propsComProxy, new LocalRateLimitStore(propsComProxy), AUTH_SEM_API_KEY);
        executar(filterComProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.1", null);
        assertThat(executar(filterComProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.2", null)
                        .getStatus())
                .isEqualTo(200);
    }

    @Test
    void deveLimitarPorChaveDeApiQuandoAutenticadaMesmoAtrasDeUmProxy() throws Exception {
        String chave = "chave-valida-para-teste-123456";
        ApiKeyAuthenticator auth = new ApiKeyAuthenticator(
                new ApiKeyProperties(true, List.of(chave), "X-API-Key", true));
        RateLimitProperties props = props(1, Duration.ofMinutes(1), false);
        RateLimitFilter filter = new RateLimitFilter(props, new LocalRateLimitStore(props), auth);

        assertThat(executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null, chave).getStatus())
                .isEqualTo(200);
        assertThat(executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.2", null, chave).getStatus())
                .isEqualTo(429);
        assertThat(executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.2", null, null).getStatus())
                .isEqualTo(200);
        assertThat(executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null, "chave-invalida").getStatus())
                .isEqualTo(200);
    }

    @Test
    void deveRetornar503QuandoBackendDeRateLimitIndisponivel() throws Exception {
        RateLimitProperties props = props(2, Duration.ofMinutes(1), false);
        RateLimitStore store = (identity, maxRequests, window) -> {
            throw new RateLimitStoreUnavailableException("Redis fora do ar", new RuntimeException("connection refused"));
        };
        RateLimitFilter filter = new RateLimitFilter(props, store, AUTH_SEM_API_KEY);

        MockHttpServletResponse response =
                executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null, null);

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString()).contains("Serviço de rate limit indisponível");
    }

    private static RateLimitProperties props(int maxRequests, Duration window, boolean trustProxyHeaders) {
        return new RateLimitProperties(true, maxRequests, window, trustProxyHeaders, "local", "b3-radar:rate-limit:", false);
    }

    private MockHttpServletResponse executar(
            RateLimitFilter filter,
            String method,
            String uri,
            String remoteAddr,
            String forwardedFor,
            String apiKey)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setRemoteAddr(remoteAddr);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        if (apiKey != null) {
            request.addHeader("X-API-Key", apiKey);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
