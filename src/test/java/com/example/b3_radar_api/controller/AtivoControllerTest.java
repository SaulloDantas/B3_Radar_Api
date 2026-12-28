package com.example.b3_radar_api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.b3_radar_api.dto.AtivoResumoResponse;
import com.example.b3_radar_api.dto.FacetasResponse;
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
    void deveListarAtivosComTodosOsFiltros() throws Exception {
        ListaAtivosResponse response = new ListaAtivosResponse(
                List.of(new AtivoResumoResponse(
                        "PETR4",
                        "PETROLEO BRASILEIRO S.A. PETROBRAS",
                        new BigDecimal("38.50"),
                        new BigDecimal("1.25"),
                        50_000_000L,
                        new BigDecimal("500000000000"),
                        "Energy Minerals",
                        "Petróleo, Gás e Biocombustíveis",
                        "stock",
                        "stock",
                        "https://icons.brapi.dev/icons/PETR4.svg",
                        "BRPETRACNPR6",
                        "Petroleo Brasileiro SA Petrobras Preference Shares",
                        "BRL",
                        "B3",
                        true,
                        null,
                        null,
                        new AtivoResumoResponse.ClassificacaoB3(
                                "Petróleo, Gás e Biocombustíveis",
                                "Petróleo, Gás e Biocombustíveis",
                                "Exploração, Refino e Distribuição"))),
                1,
                1,
                10,
                1,
                false);

        when(ativoService.listar(
                "petr", "stock", "stock", "Energy Minerals", "Petróleo, Gás e Biocombustíveis",
                null, "BRPETRACNPR6", "volume", "asc", 10, 1))
                .thenReturn(response);

        mockMvc.perform(get("/api/ativos")
                        .param("search", "petr")
                        .param("type", "stock")
                        .param("subType", "stock")
                        .param("sector", "Energy Minerals")
                        .param("subsector", "Petróleo, Gás e Biocombustíveis")
                        .param("isin", "BRPETRACNPR6")
                        .param("sortBy", "volume")
                        .param("sortOrder", "asc")
                        .param("limit", "10")
                        .param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativos[0].ticker").value("PETR4"))
                .andExpect(jsonPath("$.ativos[0].isin").value("BRPETRACNPR6"))
                .andExpect(jsonPath("$.ativos[0].moeda").value("BRL"))
                .andExpect(jsonPath("$.ativos[0].bolsa").value("B3"))
                .andExpect(jsonPath("$.ativos[0].ativoAtivo").value(true))
                .andExpect(jsonPath("$.ativos[0].classificacaoB3.segmento")
                        .value("Exploração, Refino e Distribuição"))
                .andExpect(jsonPath("$.totalItens").value(1));
    }

    @Test
    void deveAplicarValoresPadraoDeOrdenacaoEPaginacao() throws Exception {
        when(ativoService.listar(null, null, null, null, null, null, null, "volume", "desc", 20, 1))
                .thenReturn(new ListaAtivosResponse(List.of(), 1, 0, 20, 0, false));

        mockMvc.perform(get("/api/ativos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itensPorPagina").value(20));
    }

    @Test
    void deveRetornar400QuandoTipoForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("type", "crypto"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoSubTipoForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("subType", "crypto"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoTipoBdrForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("bdrType", "bond"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoSortByForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("sortBy", "market_cap_basic"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoSortOrderForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("sortOrder", "random"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoIsinForInvalido() throws Exception {
        mockMvc.perform(get("/api/ativos").param("isin", "PETR4"))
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

    @Test
    void deveListarFacetas() throws Exception {
        when(ativoService.listarFacetas()).thenReturn(new FacetasResponse(
                List.of("Energy Minerals", "Finance"),
                List.of("Petróleo, Gás e Biocombustíveis"),
                List.of("bdr", "fund", "stock"),
                List.of("etf", "fii", "stock")));

        mockMvc.perform(get("/api/ativos/facetas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.setores[0]").value("Energy Minerals"))
                .andExpect(jsonPath("$.subsetores[0]").value("Petróleo, Gás e Biocombustíveis"))
                .andExpect(jsonPath("$.tipos[0]").value("bdr"))
                .andExpect(jsonPath("$.subtipos[0]").value("etf"));
    }
}
