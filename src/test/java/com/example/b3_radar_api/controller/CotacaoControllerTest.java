package com.example.b3_radar_api.controller;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
    void deveRetornarCotacaoParaIndiceComCircunflexo() throws Exception {
        when(cotacaoService.buscar("^BVSP")).thenReturn(sampleCotacao("^BVSP", "130000.00"));

        mockMvc.perform(get("/api/cotacoes/{ticker}", "^BVSP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("^BVSP"));
    }

    @Test
    void deveRetornarCotacaoParaTickerComPonto() throws Exception {
        when(cotacaoService.buscar("IFIX.SA")).thenReturn(sampleCotacao("IFIX.SA", "3350.00"));

        mockMvc.perform(get("/api/cotacoes/{ticker}", "IFIX.SA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("IFIX.SA"));
    }

    @Test
    void deveRetornar400QuandoTickerForInvalido() throws Exception {
        mockMvc.perform(get("/api/cotacoes/AB"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/cotacoes/{ticker}", "PETR4."))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/cotacoes/{ticker}", "PETR4..SA"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/cotacoes/{ticker}", "^"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/cotacoes/{ticker}", "^^BVSP"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/cotacoes/{ticker}", "PETR4^"))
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
    void deveListarCotacoesEmLoteComIndicesETickersComPonto() throws Exception {
        when(cotacaoService.listar("PETR4,^BVSP,IFIX.SA"))
                .thenReturn(List.of(
                        sampleCotacao("PETR4", "38.50"),
                        sampleCotacao("^BVSP", "130000.00"),
                        sampleCotacao("IFIX.SA", "3350.00")));

        mockMvc.perform(get("/api/cotacoes").param("symbols", "PETR4,^BVSP,IFIX.SA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[1].ticker").value("^BVSP"))
                .andExpect(jsonPath("$[2].ticker").value("IFIX.SA"));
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
        verifyNoInteractions(cotacaoService);
    }

    @Test
    void deveEncaminharCombinacaoDependenteDoPlanoParaBrapi() throws Exception {
        HistoricoPrecoResponse historico = new HistoricoPrecoResponse("PETR4", "BRL", "1mo", "1m", List.of());
        when(cotacaoService.buscarHistorico("PETR4", "1mo", "1m")).thenReturn(historico);

        mockMvc.perform(get("/api/cotacoes/PETR4/historico")
                        .param("range", "1mo")
                        .param("interval", "1m"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.range").value("1mo"))
                .andExpect(jsonPath("$.interval").value("1m"));

        verify(cotacaoService).buscarHistorico("PETR4", "1mo", "1m");
    }

    @Test
    void deveAceitarCombinacoesValidasDeRangeEIntervalComTickerEspecial() throws Exception {
        HistoricoPrecoResponse historico = new HistoricoPrecoResponse(
                "IFIX.SA", "BRL", "2y", "1h", List.of());
        when(cotacaoService.buscarHistorico("IFIX.SA", "2y", "1h")).thenReturn(historico);

        mockMvc.perform(get("/api/cotacoes/{ticker}/historico", "IFIX.SA")
                        .param("range", "2y")
                        .param("interval", "1h"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticker").value("IFIX.SA"))
                .andExpect(jsonPath("$.range").value("2y"))
                .andExpect(jsonPath("$.interval").value("1h"));
    }

    @Test
    void deveRetornar400QuandoBrapiRejeitarCombinacaoE500ParaErroInterno() throws Exception {
        when(cotacaoService.buscarHistorico("PETR4", "10y", "1m"))
                .thenThrow(new BrapiException(HttpStatus.BAD_REQUEST, "Parâmetros inválidos rejeitados pela brapi", null));
        mockMvc.perform(get("/api/cotacoes/PETR4/historico")
                        .param("range", "10y")
                        .param("interval", "1m"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Parâmetros inválidos rejeitados pela brapi"));

        when(cotacaoService.buscar("PETR4")).thenThrow(new IllegalArgumentException("erro interno"));
        mockMvc.perform(get("/api/cotacoes/PETR4"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("Erro interno inesperado ao processar a requisição"));
    }

    @Test
    void deveAceitarRangesDocumentadosDeDoisESeteDias() throws Exception {
        when(cotacaoService.buscarHistorico("PETR4", "2d", "1d"))
                .thenReturn(new HistoricoPrecoResponse("PETR4", "BRL", "2d", "1d", List.of()));
        when(cotacaoService.buscarHistorico("PETR4", "7d", "1d"))
                .thenReturn(new HistoricoPrecoResponse("PETR4", "BRL", "7d", "1d", List.of()));

        mockMvc.perform(get("/api/cotacoes/PETR4/historico").param("range", "2d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.range").value("2d"));
        mockMvc.perform(get("/api/cotacoes/PETR4/historico").param("range", "7d"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.range").value("7d"));
    }

    @Test
    void deveRetornar400QuandoIntervalForInvalido() throws Exception {
        mockMvc.perform(get("/api/cotacoes/PETR4/historico").param("interval", "2h"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(cotacaoService);
    }

    @Test
    void deveAceitarTodosOsValoresDeRangeEIntervalDocumentados() throws Exception {
        List<String> ranges = List.of("1d", "2d", "5d", "7d", "1mo", "3mo", "6mo",
                "1y", "2y", "5y", "10y", "ytd", "max");
        List<String> intervals = List.of("1m", "2m", "5m", "15m", "30m", "60m", "90m",
                "1h", "1d", "5d", "1wk", "1mo", "3mo");

        when(cotacaoService.buscarHistorico(anyString(), anyString(), anyString())).thenAnswer(invocation -> {
            String range = invocation.getArgument(1);
            String interval = invocation.getArgument(2);
            return new HistoricoPrecoResponse("PETR4", "BRL", range, interval, List.of());
        });

        for (String range : ranges) {
            mockMvc.perform(get("/api/cotacoes/PETR4/historico")
                            .param("range", range)
                            .param("interval", "1d"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.range").value(range));
        }

        for (String interval : intervals) {
            mockMvc.perform(get("/api/cotacoes/PETR4/historico")
                            .param("range", "1mo")
                            .param("interval", interval))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.interval").value(interval));
        }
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
