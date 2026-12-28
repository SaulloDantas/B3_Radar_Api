package com.example.b3_radar_api.config;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.b3_radar_api.dto.CotacaoResponse;
import com.example.b3_radar_api.service.CotacaoService;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.api-key.enabled=true",
        "app.api-key.keys=chave-de-integracao-123456",
        "app.rate-limit.max-requests=20",
        "app.tls.hsts-enabled=true"
})
@AutoConfigureMockMvc
class ApiKeyAuthIntegrationTest {

    private static final String CHAVE = "chave-de-integracao-123456";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CotacaoService cotacaoService;

    @Test
    void devePermitirStatusSemAutenticacao() throws Exception {
        mockMvc.perform(get("/api/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(header().doesNotExist("X-RateLimit-Limit"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void deveInterpretarHstsMaxAgePadraoEmSegundos() throws Exception {
        mockMvc.perform(get("/api/status").secure(true))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security", "max-age=31536000"));
    }

    @Test
    void deveExigirApiKeyNasRotasDeDados() throws Exception {
        mockMvc.perform(get("/api/cotacoes/PETR4"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "ApiKey realm=\"b3-radar-api\""))
                .andExpect(header().exists("X-RateLimit-Limit"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void deveAceitarChaveValidaNosFormatosApiKeyEBearer() throws Exception {
        when(cotacaoService.buscar("PETR4")).thenReturn(new CotacaoResponse(
                "PETR4", "BRL", new BigDecimal("38.50"), new BigDecimal("1.25"),
                Instant.parse("2026-06-14T18:00:00Z"), "PETROBRAS PN", new BigDecimal("0.48"),
                new BigDecimal("38.10"), new BigDecimal("38.90"), new BigDecimal("37.95"),
                new BigDecimal("38.02"), 10_000_000L, new BigDecimal("100000000000"),
                "https://icons.brapi.dev/icons/PETR4.svg"));

        mockMvc.perform(get("/api/cotacoes/PETR4").header("X-API-Key", CHAVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("PETR4"))
                .andExpect(header().string("X-RateLimit-Limit", "20"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(get("/api/cotacoes/PETR4").header("Authorization", "Bearer " + CHAVE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("PETR4"));
    }

    @Test
    void deveLiberarHeaderDeAutenticacaoNoPreflightCors() throws Exception {
        mockMvc.perform(options("/api/cotacoes/PETR4")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "X-API-Key"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Headers", "X-API-Key"));
    }
}
