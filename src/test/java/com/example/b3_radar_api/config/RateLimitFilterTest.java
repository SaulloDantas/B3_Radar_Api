package com.example.b3_radar_api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {

    @Test
    void deveBloquearRequisicoesAcimaDoLimitePorIp() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(new RateLimitProperties(true, 2, Duration.ofMinutes(1), false));

        MockHttpServletResponse r1 = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null);
        MockHttpServletResponse r2 = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null);
        MockHttpServletResponse r3 = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.1", null);
        MockHttpServletResponse outroIp = executar(filter, "GET", "/api/cotacoes/PETR4", "10.0.0.2", null);

        assertThat(r1.getStatus()).isEqualTo(200);
        assertThat(r1.getHeader("X-RateLimit-Remaining")).isEqualTo("1");
        assertThat(r2.getStatus()).isEqualTo(200);
        assertThat(r2.getHeader("X-RateLimit-Remaining")).isEqualTo("0");
        assertThat(r3.getStatus()).isEqualTo(429);
        assertThat(r3.getHeader("Retry-After")).isEqualTo("60");
        assertThat(r3.getContentAsString()).contains("Limite de requisições por IP excedido");
        assertThat(outroIp.getStatus()).isEqualTo(200);
    }

    @Test
    void deveIgnorarStatusOptionsEDocumentacao() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(new RateLimitProperties(true, 1, Duration.ofMinutes(1), false));

        assertThat(executar(filter, "GET", "/api/status", "10.0.0.1", null).getStatus()).isEqualTo(200);
        assertThat(executar(filter, "GET", "/api/status", "10.0.0.1", null).getStatus()).isEqualTo(200);
        assertThat(executar(filter, "OPTIONS", "/api/cotacoes/PETR4", "10.0.0.1", null).getStatus()).isEqualTo(200);
        assertThat(executar(filter, "GET", "/swagger-ui.html", "10.0.0.1", null).getStatus()).isEqualTo(200);
    }

    @Test
    void deveRespeitarXForwardedForApenasQuandoHabilitado() throws Exception {
        RateLimitFilter filterSemProxy =
                new RateLimitFilter(new RateLimitProperties(true, 1, Duration.ofMinutes(1), false));
        executar(filterSemProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.1");
        assertThat(executar(filterSemProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.2").getStatus())
                .isEqualTo(429);

        RateLimitFilter filterComProxy =
                new RateLimitFilter(new RateLimitProperties(true, 1, Duration.ofMinutes(1), true));
        executar(filterComProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.1");
        assertThat(executar(filterComProxy, "GET", "/api/cotacoes/PETR4", "127.0.0.1", "203.0.113.2").getStatus())
                .isEqualTo(200);
    }

    private MockHttpServletResponse executar(
            RateLimitFilter filter, String method, String uri, String remoteAddr, String forwardedFor)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setRemoteAddr(remoteAddr);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
