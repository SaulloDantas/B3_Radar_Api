package com.example.b3_radar_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.b3_radar_api.client.BrapiAssetListResponse;
import com.example.b3_radar_api.client.BrapiClient;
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
    void deveListarAtivosComPaginacao() {
        BrapiAssetListResponse response = new BrapiAssetListResponse(
                List.of(new BrapiAssetListResponse.StockItem(
                        "PETR4",
                        "PETROBRAS PN",
                        new BigDecimal("38.50"),
                        new BigDecimal("1.25"),
                        50_000_000L,
                        new BigDecimal("500000000000"),
                        "https://icons.brapi.dev/icons/PETR4.svg",
                        "Energy Minerals",
                        "Oil & Gas",
                        "stock",
                        "stock")),
                List.of("Energy Minerals"),
                1,
                5,
                20,
                95,
                true);

        when(brapiClient.listarAtivos("petr", "stock", "Energy Minerals", "volume", 20, 1))
                .thenReturn(response);

        ListaAtivosResponse result = service.listar("petr", "stock", "Energy Minerals", "volume", 20, 1);

        assertThat(result.ativos()).hasSize(1);
        assertThat(result.ativos().getFirst().ticker()).isEqualTo("PETR4");
        assertThat(result.ativos().getFirst().preco()).isEqualByComparingTo("38.50");
        assertThat(result.ativos().getFirst().variacaoPercentual()).isEqualByComparingTo("1.25");
        assertThat(result.ativos().getFirst().valorMercado()).isEqualByComparingTo("500000000000");
        assertThat(result.ativos().getFirst().subsetor()).isEqualTo("Oil & Gas");
        assertThat(result.ativos().getFirst().logoUrl()).isEqualTo("https://icons.brapi.dev/icons/PETR4.svg");
        assertThat(result.paginaAtual()).isEqualTo(1);
        assertThat(result.totalPaginas()).isEqualTo(5);
        assertThat(result.totalItens()).isEqualTo(95);
        assertThat(result.temProximaPagina()).isTrue();
    }

    @Test
    void deveRetornarListaVaziaQuandoRespostaForNula() {
        when(brapiClient.listarAtivos(null, null, null, "volume", 20, 1)).thenReturn(null);

        ListaAtivosResponse result = service.listar(null, null, null, "volume", 20, 1);

        assertThat(result.ativos()).isEmpty();
        assertThat(result.totalItens()).isZero();
        assertThat(result.temProximaPagina()).isFalse();
    }

    @Test
    void deveListarSetoresDeduplicadosEOrdenados() {
        BrapiAssetListResponse response = new BrapiAssetListResponse(
                List.of(),
                Arrays.asList("Utilities", " Finance ", null, "", "energy minerals", "Finance"),
                1,
                1,
                1,
                0,
                false);

        when(brapiClient.listarAtivos(null, null, null, null, 1, 1)).thenReturn(response);

        List<String> setores = service.listarSetores();

        assertThat(setores).containsExactly("energy minerals", "Finance", "Utilities");
    }
}
