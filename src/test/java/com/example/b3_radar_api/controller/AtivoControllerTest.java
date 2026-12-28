package com.example.b3_radar_api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.b3_radar_api.dto.AtivoResumoResponse;
import com.example.b3_radar_api.dto.ListaAtivosResponse;
import com.example.b3_radar_api.service.AtivoService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AtivoController.class)
class AtivoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AtivoService ativoService;

    @Test
    void deveListarAtivosComFiltros() throws Exception {
        ListaAtivosResponse response = new ListaAtivosResponse(
                List.of(new AtivoResumoResponse(
                        "PETR4",
                        "PETROBRAS PN",
                        new BigDecimal("38.50"),
                        new BigDecimal("1.25"),
                        50_000_000L,
                        new BigDecimal("500000000000"),
                        "Energy Minerals",
                        "Oil & Gas",
                        "stock",
                        "stock",
                        "https://icons.brapi.dev/icons/PETR4.svg")),
                1,
                1,
                10,
                1,
                false);

        when(ativoService.listar("petr", "stock", "Energy Minerals", "volume", 10, 1))
                .thenReturn(response);

        mockMvc.perform(get("/api/ativos")
                        .param("search", "petr")
                        .param("type", "stock")
                        .param("sector", "Energy Minerals")
                        .param("sortBy", "volume")
                        .param("limit", "10")
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativos[0].ticker").value("PETR4"))
                .andExpect(jsonPath("$.totalItens").value(1));
    }

    @Test
    void deveRetornar400QuandoTipoForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("type", "crypto"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoLimitExcederMaximo() throws Exception {
        mockMvc.perform(get("/api/ativos").param("limit", "500"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveListarSetores() throws Exception {
        when(ativoService.listarSetores()).thenReturn(List.of("Energy Minerals", "Finance"));

        mockMvc.perform(get("/api/ativos/setores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Energy Minerals"))
                .andExpect(jsonPath("$[1]").value("Finance"));
    }
}
