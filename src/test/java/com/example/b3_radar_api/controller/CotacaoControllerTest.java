package com.example.b3_radar_api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.b3_radar_api.dto.CotacaoResponse;
import com.example.b3_radar_api.dto.DividendoResponse;
import com.example.b3_radar_api.dto.HistoricoPrecoResponse;
import com.example.b3_radar_api.exception.BrapiException;
import com.example.b3_radar_api.exception.CotacaoNaoEncontradaException;
import com.example.b3_radar_api.service.CotacaoService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CotacaoController.class)
class CotacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CotacaoService cotacaoService;

    private CotacaoResponse sampleCotacao(String ticker, String preco) {
        return new CotacaoResponse(
                ticker,
                "BRL",
                new BigDecimal(preco),
                new BigDecimal("1.25"),
                Instant.parse("2026-06-14T18:00:00Z"),
                ticker + " NAME",
                new BigDecimal("0.48"),
                new BigDecimal("38.10"),
                new BigDecimal("38.90"),
                new BigDecimal("37.95"),
                new BigDecimal("38.02"),
                10_000_000L,
                new BigDecimal("100000000000"),
                "https://icons.brapi.dev/icons/" + ticker + ".svg");
    }

    @Test
    void deveRetornarCotacaoPorTickerComHeadersDeRateLimit() throws Exception {
        when(cotacaoService.buscar("PETR4")).thenReturn(sampleCotacao("PETR4", "38.50"));

        mockMvc.perform(get("/api/cotacoes/PETR4"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-RateLimit-Limit"))
                .andExpect(header().exists("X-RateLimit-Remaining"))
                .andExpect(jsonPath("$.ticker").value("PETR4"))
                .andExpect(jsonPath("$.moeda").value("BRL"))
                .andExpect(jsonPath("$.preco").value(38.50))
                .andExpect(jsonPath("$.nome").value("PETR4 NAME"));
    }

    @Test
    void deveRetornar400QuandoTickerForInvalido() throws Exception {
        mockMvc.perform(get("/api/cotacoes/AB"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar404QuandoCotacaoNaoForEncontrada() throws Exception {
        when(cotacaoService.buscar("XXXX9")).thenThrow(new CotacaoNaoEncontradaException("XXXX9"));

        mockMvc.perform(get("/api/cotacoes/XXXX9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Cotação não encontrada para: XXXX9"));
    }

    @Test
    void deveRetornar502QuandoBrapiFalhar() throws Exception {
        when(cotacaoService.buscar("PETR4"))
                .thenThrow(new BrapiException(HttpStatus.BAD_GATEWAY, "Falha ao consultar a brapi", null));

        mockMvc.perform(get("/api/cotacoes/PETR4"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("Falha ao consultar a brapi"));
    }

    @Test
    void deveListarCotacoesEmLote() throws Exception {
        when(cotacaoService.listar("PETR4,VALE3"))
                .thenReturn(List.of(sampleCotacao("PETR4", "38.50"), sampleCotacao("VALE3", "62.10")));

        mockMvc.perform(get("/api/cotacoes").param("symbols", "PETR4,VALE3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].ticker").value("PETR4"))
                .andExpect(jsonPath("$[1].ticker").value("VALE3"));
    }

    @Test
    void deveRetornar400QuandoListaDeSymbolsForInvalida() throws Exception {
        mockMvc.perform(get("/api/cotacoes").param("symbols", "PETR4,12"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornarHistoricoDePrecos() throws Exception {
        HistoricoPrecoResponse historico = new HistoricoPrecoResponse(
                "PETR4",
                "BRL",
                "3mo",
                "1d",
                List.of(new HistoricoPrecoResponse.PontoHistorico(
                        Instant.parse("2026-06-14T00:00:00Z"),
                        new BigDecimal("37.20"),
                        new BigDecimal("37.85"),
                        new BigDecimal("37.10"),
                        new BigDecimal("37.60"),
                        new BigDecimal("36.10"),
                        45_000_000L)));

        when(cotacaoService.buscarHistorico("PETR4", "3mo", "1d")).thenReturn(historico);

        mockMvc.perform(get("/api/cotacoes/PETR4/historico")
                        .param("range", "3mo")
                        .param("interval", "1d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("PETR4"))
                .andExpect(jsonPath("$.range").value("3mo"))
                .andExpect(jsonPath("$.precos[0].fechamentoAjustado").value(36.10));
    }

    @Test
    void deveRetornar400QuandoRangeForInvalido() throws Exception {
        mockMvc.perform(get("/api/cotacoes/PETR4/historico").param("range", "99y"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornarDividendos() throws Exception {
        DividendoResponse dividendos = new DividendoResponse(
                "ITSA4",
                List.of(new DividendoResponse.ProventoResponse(
                        "JCP",
                        new BigDecimal("0.024242"),
                        Instant.parse("2026-10-01T03:00:00Z"),
                        Instant.parse("2026-08-31T03:00:00Z"),
                        null,
                        "2T2026",
                        "BRITSAACNPR7")));

        when(cotacaoService.buscarDividendos("ITSA4")).thenReturn(dividendos);

        mockMvc.perform(get("/api/cotacoes/ITSA4/dividendos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("ITSA4"))
                .andExpect(jsonPath("$.proventos[0].tipo").value("JCP"))
                .andExpect(jsonPath("$.proventos[0].valor").value(0.024242));
    }
}
