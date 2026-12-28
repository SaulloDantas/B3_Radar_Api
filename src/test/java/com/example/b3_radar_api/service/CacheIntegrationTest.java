package com.example.b3_radar_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiQuoteResponse;
import com.example.b3_radar_api.client.BrapiTickerFiltros;
import com.example.b3_radar_api.client.BrapiTickerListResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class CacheIntegrationTest {

    @Autowired
    private CotacaoService cotacaoService;

    @Autowired
    private TickerService tickerService;

    @Autowired
    private AtivoService ativoService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private BrapiClient brapiClient;

    @BeforeEach
    void limparCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

    @Test
    void deveReaproveitarCacheAoBuscarMesmoTicker() {
        when(brapiClient.buscarCotacoes("PETR4")).thenReturn(new BrapiQuoteResponse(List.of(
                new BrapiQuoteResponse.Result("PETR4", new BrapiQuoteResponse.Data(
                        "PETROBRAS PN", null, "BRL", new BigDecimal("38.50"), null, BigDecimal.ONE,
                        null, null, null, null, 100L, null, Instant.EPOCH, null)))));

        cotacaoService.buscar("PETR4");
        cotacaoService.buscar("petr4");

        verify(brapiClient, times(1)).buscarCotacoes("PETR4");
    }

    @Test
    void deveReaproveitarCacheEmLoteIndependenteDaOrdemEDuplicatas() {
        when(brapiClient.buscarCotacoes("PETR4,VALE3")).thenReturn(new BrapiQuoteResponse(List.of(
                new BrapiQuoteResponse.Result("PETR4", new BrapiQuoteResponse.Data(
                        "PETROBRAS PN", null, "BRL", new BigDecimal("38.50"), null, BigDecimal.ONE,
                        null, null, null, null, 100L, null, Instant.EPOCH, null)),
                new BrapiQuoteResponse.Result("VALE3", new BrapiQuoteResponse.Data(
                        "VALE ON", null, "BRL", new BigDecimal("62.10"), null, BigDecimal.ZERO,
                        null, null, null, null, 200L, null, Instant.EPOCH, null)))));

        cotacaoService.listar("PETR4,VALE3");
        cotacaoService.listar("vale3,petr4,VALE3");

        verify(brapiClient, times(1)).buscarCotacoes("PETR4,VALE3");
    }

    @Test
    void deveReaproveitarCacheNaListagemCompletaDeTickers() {
        when(brapiClient.listarTickers(1, TickerService.LIMITE_POR_PAGINA))
                .thenReturn(new BrapiTickerListResponse(
                        List.of(new BrapiTickerListResponse.TickerItem(
                                "PETR4", "PETROBRAS PN", null, "stock", "stock", "BRL",
                                "Energy Minerals", "Oil & Gas", null,
                                new BrapiTickerListResponse.QuoteSummary(
                                        new BigDecimal("38.50"), BigDecimal.ONE, 100L, null))),
                        new BrapiTickerListResponse.Pagination(1, TickerService.LIMITE_POR_PAGINA, 1, 1, false)));

        assertThat(tickerService.listarTodos()).hasSize(1);
        assertThat(tickerService.listarTodos()).hasSize(1);

        verify(brapiClient, times(1)).listarTickers(1, TickerService.LIMITE_POR_PAGINA);
    }

    @Test
    void deveReaproveitarCacheNaBuscaDeAtivosNormalizandoFiltros() {
        BrapiTickerFiltros filtros = new BrapiTickerFiltros(
                "petr", "stock", "stock", "Energy Minerals", null, null, null, "volume", "desc", 1, 20);
        when(brapiClient.listarTickers(filtros)).thenReturn(new BrapiTickerListResponse(
                List.of(),
                new BrapiTickerListResponse.Pagination(1, 20, 0, 0, false),
                null));

        ativoService.listar("petr", "stock", "stock", "Energy Minerals", null, null, null, "volume", "desc", 20, 1);
        ativoService.listar(" PETR ", "STOCK", "STOCK", "energy minerals", null, null, null, "volume", "DESC", 20, 1);

        verify(brapiClient, times(1)).listarTickers(filtros);
    }
}
