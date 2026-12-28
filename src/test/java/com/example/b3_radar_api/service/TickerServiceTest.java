package com.example.b3_radar_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiTickerListResponse;
import com.example.b3_radar_api.dto.TickerCotacaoResponse;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TickerServiceTest {

    private static final int LIMITE = TickerService.LIMITE_POR_PAGINA;

    @Mock
    private BrapiClient brapiClient;

    @InjectMocks
    private TickerService service;

    private BrapiTickerListResponse.TickerItem item(String symbol, String name, String preco) {
        return new BrapiTickerListResponse.TickerItem(
                symbol,
                name,
                name != null ? name + " LTDA" : "Nome Longo S.A.",
                "stock",
                "stock",
                "BRL",
                "Energy Minerals",
                "Oil & Gas",
                "https://icons.brapi.dev/icons/" + symbol + ".svg",
                preco != null
                        ? new BrapiTickerListResponse.QuoteSummary(
                                new BigDecimal(preco), new BigDecimal("1.25"), 34_000_000L, new BigDecimal("500000000000"))
                        : null);
    }

    private BrapiTickerListResponse pagina(
            List<BrapiTickerListResponse.TickerItem> itens, int page, int totalPages, Boolean hasNextPage) {
        return new BrapiTickerListResponse(
                itens,
                new BrapiTickerListResponse.Pagination(page, LIMITE, 3, totalPages, hasNextPage));
    }

    @Test
    void deveBuscarTodasAsPaginasDeduplicarOrdenarEMapearCampos() {
        when(brapiClient.listarTickers(1, LIMITE)).thenReturn(pagina(
                Arrays.asList(
                        item("vale3", "VALE ON", "62.10"),
                        item("PETR4", "PETROBRAS PN", "38.50"),
                        null,
                        item("   ", "SEM TICKER", "1.00")),
                1,
                2,
                true));
        when(brapiClient.listarTickers(2, LIMITE)).thenReturn(pagina(
                List.of(
                        item("PETR4", "DUPLICADO", "99.99"),
                        item(" itub4 ", null, null)),
                2,
                2,
                false));

        List<TickerCotacaoResponse> resultado = service.listarTodos();

        assertThat(resultado).extracting(TickerCotacaoResponse::ticker)
                .containsExactly("ITUB4", "PETR4", "VALE3");

        TickerCotacaoResponse petr = resultado.get(1);
        assertThat(petr.nome()).isEqualTo("PETROBRAS PN");
        assertThat(petr.preco()).isEqualByComparingTo("38.50");
        assertThat(petr.variacaoPercentual()).isEqualByComparingTo("1.25");
        assertThat(petr.volume()).isEqualTo(34_000_000L);
        assertThat(petr.valorMercado()).isEqualByComparingTo("500000000000");
        assertThat(petr.moeda()).isEqualTo("BRL");
        assertThat(petr.tipo()).isEqualTo("stock");
        assertThat(petr.setor()).isEqualTo("Energy Minerals");

        TickerCotacaoResponse semQuote = resultado.getFirst();
        assertThat(semQuote.nome()).isEqualTo("Nome Longo S.A.");
        assertThat(semQuote.preco()).isNull();
        assertThat(semQuote.volume()).isNull();
        assertThat(semQuote.valorMercado()).isNull();

        verify(brapiClient, times(1)).listarTickers(1, LIMITE);
        verify(brapiClient, times(1)).listarTickers(2, LIMITE);
    }

    @Test
    void devePararQuandoProximaPaginaVierNulaOuVaziaMesmoComHasNextPage() {
        when(brapiClient.listarTickers(1, LIMITE)).thenReturn(pagina(
                List.of(item("PETR4", "PETROBRAS PN", "38.50")), 1, 5, true));
        when(brapiClient.listarTickers(2, LIMITE)).thenReturn(null);

        List<TickerCotacaoResponse> resultado = service.listarTodos();

        assertThat(resultado).hasSize(1);
        verify(brapiClient, times(1)).listarTickers(1, LIMITE);
        verify(brapiClient, times(1)).listarTickers(2, LIMITE);
    }

    @Test
    void deveUsarTotalPagesQuandoHasNextPageForNulo() {
        when(brapiClient.listarTickers(1, LIMITE)).thenReturn(pagina(
                List.of(item("PETR4", "PETROBRAS PN", "38.50")), 1, 2, null));
        when(brapiClient.listarTickers(2, LIMITE)).thenReturn(pagina(
                List.of(item("VALE3", "VALE ON", "62.10")), 2, 2, null));

        List<TickerCotacaoResponse> resultado = service.listarTodos();

        assertThat(resultado).extracting(TickerCotacaoResponse::ticker)
                .containsExactly("PETR4", "VALE3");
        verify(brapiClient, times(1)).listarTickers(1, LIMITE);
        verify(brapiClient, times(1)).listarTickers(2, LIMITE);
    }

    @Test
    void deveRetornarListaVaziaQuandoPrimeiraPaginaForNula() {
        when(brapiClient.listarTickers(1, LIMITE)).thenReturn(null);

        assertThat(service.listarTodos()).isEmpty();
    }
}
