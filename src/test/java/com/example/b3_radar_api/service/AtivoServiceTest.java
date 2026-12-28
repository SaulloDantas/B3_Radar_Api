package com.example.b3_radar_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiTickerFiltros;
import com.example.b3_radar_api.client.BrapiTickerListResponse;
import com.example.b3_radar_api.dto.FacetasResponse;
import com.example.b3_radar_api.dto.ListaAtivosResponse;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AtivoServiceTest {

    @Mock
    private BrapiClient brapiClient;

    @InjectMocks
    private AtivoService service;

    @Test
    void deveListarAtivosComPaginacaoECamposCompletos() {
        BrapiTickerListResponse response = new BrapiTickerListResponse(
                List.of(new BrapiTickerListResponse.TickerItem(
                        "PETR4",
                        "PETROLEO BRASILEIRO S.A. PETROBRAS",
                        "Petroleo Brasileiro SA Petrobras Preference Shares",
                        "stock",
                        "stock",
                        "BRL",
                        "Energy Minerals",
                        "Petróleo, Gás e Biocombustíveis",
                        "https://icons.brapi.dev/icons/PETR4.svg",
                        new BrapiTickerListResponse.QuoteSummary(
                                new BigDecimal("38.50"), new BigDecimal("1.25"), 50_000_000L,
                                new BigDecimal("500000000000")),
                        "BRPETRACNPR6",
                        "B3",
                        true,
                        null,
                        null,
                        new BrapiTickerListResponse.Classification(
                                "Petróleo, Gás e Biocombustíveis",
                                "Petróleo, Gás e Biocombustíveis",
                                "Exploração, Refino e Distribuição"),
                        null)),
                new BrapiTickerListResponse.Pagination(1, 20, 95, 5, true),
                null);

        when(brapiClient.listarTickers(new BrapiTickerFiltros(
                "petr", "stock", "stock", "Energy Minerals", "Petróleo, Gás e Biocombustíveis",
                null, null, "volume", "desc", 1, 20)))
                .thenReturn(response);

        ListaAtivosResponse result = service.listar(
                "petr", "stock", "stock", "Energy Minerals", "Petróleo, Gás e Biocombustíveis",
                null, null, "volume", "desc", 20, 1);

        assertThat(result.ativos()).hasSize(1);
        var ativo = result.ativos().getFirst();
        assertThat(ativo.ticker()).isEqualTo("PETR4");
        assertThat(ativo.nome()).isEqualTo("PETROLEO BRASILEIRO S.A. PETROBRAS");
        assertThat(ativo.nomeLongo()).isEqualTo("Petroleo Brasileiro SA Petrobras Preference Shares");
        assertThat(ativo.preco()).isEqualByComparingTo("38.50");
        assertThat(ativo.variacaoPercentual()).isEqualByComparingTo("1.25");
        assertThat(ativo.volume()).isEqualTo(50_000_000L);
        assertThat(ativo.valorMercado()).isEqualByComparingTo("500000000000");
        assertThat(ativo.setor()).isEqualTo("Energy Minerals");
        assertThat(ativo.subsetor()).isEqualTo("Petróleo, Gás e Biocombustíveis");
        assertThat(ativo.tipo()).isEqualTo("stock");
        assertThat(ativo.subtipo()).isEqualTo("stock");
        assertThat(ativo.logoUrl()).isEqualTo("https://icons.brapi.dev/icons/PETR4.svg");
        assertThat(ativo.isin()).isEqualTo("BRPETRACNPR6");
        assertThat(ativo.moeda()).isEqualTo("BRL");
        assertThat(ativo.bolsa()).isEqualTo("B3");
        assertThat(ativo.ativoAtivo()).isTrue();
        assertThat(ativo.classificacaoB3().segmento()).isEqualTo("Exploração, Refino e Distribuição");
        assertThat(result.paginaAtual()).isEqualTo(1);
        assertThat(result.totalPaginas()).isEqualTo(5);
        assertThat(result.itensPorPagina()).isEqualTo(20);
        assertThat(result.totalItens()).isEqualTo(95);
        assertThat(result.temProximaPagina()).isTrue();
    }

    @Test
    void deveMapearCamposDeBdr() {
        BrapiTickerListResponse response = new BrapiTickerListResponse(
                List.of(new BrapiTickerListResponse.TickerItem(
                        "AAPL34",
                        "APPLE INC",
                        null,
                        "bdr",
                        "bdr",
                        "BRL",
                        null,
                        null,
                        null,
                        null,
                        "BRAAPLBBF40",
                        "B3",
                        true,
                        new BigDecimal("0.05"),
                        "stock",
                        null,
                        new BrapiTickerListResponse.Classification("Tecnologia", "Hardware", "Computadores"))),
                new BrapiTickerListResponse.Pagination(1, 20, 1, 1, false),
                null);

        when(brapiClient.listarTickers(new BrapiTickerFiltros(
                null, "bdr", "bdr", null, null, "stock", null, "marketCap", "desc", 1, 20)))
                .thenReturn(response);

        ListaAtivosResponse result = service.listar(
                null, "bdr", "bdr", null, null, "stock", null, "marketCap", "desc", 20, 1);

        var ativo = result.ativos().getFirst();
        assertThat(ativo.proporcaoBdr()).isEqualByComparingTo("0.05");
        assertThat(ativo.tipoBdr()).isEqualTo("stock");
        assertThat(ativo.classificacaoB3()).isNull();
        assertThat(ativo.preco()).isNull();
        assertThat(result.temProximaPagina()).isFalse();
    }

    @Test
    void deveRetornarListaVaziaQuandoRespostaForNula() {
        when(brapiClient.listarTickers(new BrapiTickerFiltros(
                null, null, null, null, null, null, null, "volume", "desc", 1, 20))).thenReturn(null);

        ListaAtivosResponse result = service.listar(
                null, null, null, null, null, null, null, "volume", "desc", 20, 1);

        assertThat(result.ativos()).isEmpty();
        assertThat(result.totalItens()).isZero();
        assertThat(result.temProximaPagina()).isFalse();
    }

    @Test
    void deveListarSetoresDeduplicadosEOrdenados() {
        BrapiTickerListResponse response = new BrapiTickerListResponse(
                List.of(),
                null,
                new BrapiTickerListResponse.Facets(
                        Arrays.asList("Utilities", " Finance ", null, "", "energy minerals", "Finance"),
                        List.of("Comércio"),
                        List.of("stock"),
                        List.of("stock")));

        when(brapiClient.listarTickers(BrapiTickerFiltros.pagina(1, 1))).thenReturn(response);

        List<String> setores = service.listarSetores();

        assertThat(setores).containsExactly("energy minerals", "Finance", "Utilities");
    }

    @Test
    void deveListarFacetasDeduplicadasEOrdenadas() {
        BrapiTickerListResponse response = new BrapiTickerListResponse(
                List.of(),
                null,
                new BrapiTickerListResponse.Facets(
                        Arrays.asList("Utilities", " Finance ", "Finance"),
                        Arrays.asList(" Comércio ", "Comércio", null),
                        Arrays.asList("bdr", "stock", "fund"),
                        Arrays.asList("fii", "etf", "stock")));

        when(brapiClient.listarTickers(BrapiTickerFiltros.pagina(1, 1))).thenReturn(response);

        FacetasResponse facetas = service.listarFacetas();

        assertThat(facetas.setores()).containsExactly("Finance", "Utilities");
        assertThat(facetas.subsetores()).containsExactly("Comércio");
        assertThat(facetas.tipos()).containsExactly("bdr", "fund", "stock");
        assertThat(facetas.subtipos()).containsExactly("etf", "fii", "stock");
    }

    @Test
    void deveRetornarFacetasVaziasQuandoFacetsForNulo() {
        when(brapiClient.listarTickers(BrapiTickerFiltros.pagina(1, 1)))
                .thenReturn(new BrapiTickerListResponse(List.of(), null, null));

        FacetasResponse facetas = service.listarFacetas();

        assertThat(facetas.setores()).isEmpty();
        assertThat(facetas.subsetores()).isEmpty();
        assertThat(facetas.tipos()).isEmpty();
        assertThat(facetas.subtipos()).isEmpty();
    }
}
