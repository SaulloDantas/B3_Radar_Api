package com.example.b3_radar_api.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.b3_radar_api.dto.TickerCotacaoResponse;
import com.example.b3_radar_api.exception.BrapiException;
import com.example.b3_radar_api.service.TickerService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TickerController.class)
class TickerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TickerService tickerService;

    private TickerCotacaoResponse sampleTicker(String ticker, String preco) {
        return new TickerCotacaoResponse(
                ticker,
                ticker + " NOME",
                new BigDecimal(preco),
                new BigDecimal("1.25"),
                34_000_000L,
                new BigDecimal("500000000000"),
                "BRL",
                "stock",
                "stock",
                "Energy Minerals",
                "Oil & Gas",
                "https://icons.brapi.dev/icons/" + ticker + ".svg");
    }

    @Test
    void deveListarTodosOsTickersComCotacoes() throws Exception {
        when(tickerService.listarTodos()).thenReturn(List.of(
                sampleTicker("PETR4", "38.50"),
                sampleTicker("VALE3", "62.10")));

        mockMvc.perform(get("/api/tickers"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-RateLimit-Limit"))
                .andExpect(header().exists("X-RateLimit-Remaining"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].ticker").value("PETR4"))
                .andExpect(jsonPath("$[0].preco").value(38.50))
                .andExpect(jsonPath("$[0].variacaoPercentual").value(1.25))
                .andExpect(jsonPath("$[0].volume").value(34_000_000))
                .andExpect(jsonPath("$[0].moeda").value("BRL"))
                .andExpect(jsonPath("$[1].ticker").value("VALE3"));
    }

    @Test
    void deveRetornarListaVaziaQuandoNaoHouverTickers() throws Exception {
        when(tickerService.listarTodos()).thenReturn(List.of());

        mockMvc.perform(get("/api/tickers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deveRetornarErroQuandoBrapiFalhar() throws Exception {
        when(tickerService.listarTodos())
                .thenThrow(new BrapiException(HttpStatus.FORBIDDEN, "Recurso não permitido pelo plano atual da brapi", null));

        mockMvc.perform(get("/api/tickers"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Recurso não permitido pelo plano atual da brapi"));
    }
}
