package com.example.b3_radar_api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiKeyAuthFilterTest {

    private static final String CHAVE_VALIDADA = "chave-valida-para-teste-123456";

    private final ApiKeyAuthenticator authenticator = new ApiKeyAuthenticator(
            new ApiKeyProperties(true, List.of(CHAVE_VALIDADA), "X-API-Key", true));
    private final ApiKeyAuthFilter filter = new ApiKeyAuthFilter(authenticator);

    @Test
    void deveRejeitarRequisicaoSemApiKeyComProblemDetail() throws Exception {
        MockHttpServletResponse response = executar("GET", "/api/cotacoes/PETR4", null, null);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("WWW-Authenticate")).isEqualTo("ApiKey realm=\"b3-radar-api\"");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(response.getContentAsString()).contains("\"status\":401", "API key ausente ou inválida");
        assertThat(response.getContentAsString()).doesNotContain(CHAVE_VALIDADA);
    }

    @Test
    void deveRejeitarApiKeyInvalida() throws Exception {
        MockHttpServletResponse response = executar("GET", "/api/cotacoes/PETR4", "X-API-Key", "outra-chave-invalida");

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void deveAceitarApiKeyValidaNoHeaderConfiguradoOuBearer() throws Exception {
        assertThat(executar("GET", "/api/cotacoes/PETR4", "X-API-Key", CHAVE_VALIDADA).getStatus())
                .isEqualTo(200);
        assertThat(executar("GET", "/api/cotacoes/PETR4", "Authorization", "Bearer " + CHAVE_VALIDADA).getStatus())
                .isEqualTo(200);
        assertThat(executar("GET", "/api/cotacoes/PETR4", "Authorization", "bearer " + CHAVE_VALIDADA).getStatus())
                .isEqualTo(200);
    }

    @Test
    void deveDispensarAutenticacaoEmStatusOptionsEDocumentacao() throws Exception {
        assertThat(executar("GET", "/api/status", null, null).getStatus()).isEqualTo(200);
        assertThat(executar("OPTIONS", "/api/cotacoes/PETR4", null, null).getStatus()).isEqualTo(200);
        assertThat(executar("GET", "/swagger-ui.html", null, null).getStatus()).isEqualTo(200);
    }

    @Test
    void naoDeveVazarChaveNoIdentificadorDoCliente() {
        assertThat(authenticator.clientIdentity(CHAVE_VALIDADA))
                .startsWith("key:")
                .doesNotContain(CHAVE_VALIDADA);
    }

    private MockHttpServletResponse executar(String method, String uri, String headerName, String headerValue)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        if (headerName != null) {
            request.addHeader(headerName, headerValue);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
