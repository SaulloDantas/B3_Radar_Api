package com.example.b3_radar_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.b3_radar_api.client.BrapiClient;
import com.example.b3_radar_api.client.BrapiDividendsResponse;
import com.example.b3_radar_api.client.BrapiHistoricalResponse;
import com.example.b3_radar_api.client.BrapiQuoteResponse;
import com.example.b3_radar_api.dto.CotacaoResponse;
import com.example.b3_radar_api.dto.DividendoResponse;
import com.example.b3_radar_api.dto.HistoricoPrecoResponse;
import com.example.b3_radar_api.exception.CotacaoNaoEncontradaException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CotacaoServiceTest {

    @Mock
    private BrapiClient brapiClient;

    @InjectMocks
    private CotacaoService service;

    @Test
    void deveBuscarCotacaoNormalizandoTickerEMapeandoCampos() {
        Instant agora = Instant.parse("2026-06-14T18:00:00Z");
        BrapiQuoteResponse response = new BrapiQuoteResponse(List.of(
                new BrapiQuoteResponse.Result(
                        "PETR4",
                        new BrapiQuoteResponse.Data(
                                "PETROBRAS PN",
                                "Petróleo Brasileiro S.A.",
                                "BRL",
                                new BigDecimal("38.50"),
                                new BigDecimal("0.48"),
                                new BigDecimal("1.26"),
                                new BigDecimal("38.10"),
                                new BigDecimal("38.90"),
                                new BigDecimal("37.95"),
                                new BigDecimal("38.02"),
                                34_024_700L,
                                new BigDecimal("502000000000"),
                                agora,
                                "https://icons.brapi.dev/icons/PETR4.svg"))));

        when(brapiClient.buscarCotacoes("PETR4")).thenReturn(response);

        CotacaoResponse cotacao = service.buscar(" petr4 ");

        verify(brapiClient).buscarCotacoes("PETR4");
        assertThat(cotacao.ticker()).isEqualTo("PETR4");
        assertThat(cotacao.nome()).isEqualTo("PETROBRAS PN");
        assertThat(cotacao.moeda()).isEqualTo("BRL");
        assertThat(cotacao.preco()).isEqualByComparingTo("38.50");
        assertThat(cotacao.variacaoPercentual()).isEqualByComparingTo("1.26");
        assertThat(cotacao.volume()).isEqualTo(34_024_700L);
        assertThat(cotacao.dataHora()).isEqualTo(agora);
    }

    @Test
    void deveUsarLongNameQuandoShortNameForNulo() {
        BrapiQuoteResponse response = new BrapiQuoteResponse(List.of(
                new BrapiQuoteResponse.Result(
                        "VALE3",
                        new BrapiQuoteResponse.Data(
                                null,
                                "Vale S.A.",
                                "BRL",
                                new BigDecimal("60.00"),
                                null,
                                BigDecimal.ZERO,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                Instant.EPOCH,
                                null))));

        when(brapiClient.buscarCotacoes("VALE3")).thenReturn(response);

        CotacaoResponse cotacao = service.buscar("vale3");

        assertThat(cotacao.nome()).isEqualTo("Vale S.A.");
    }

    @Test
    void deveListarNormalizandoDeduplicandoOrdenandoEFiltrandoDadosNulos() {
        BrapiQuoteResponse response = new BrapiQuoteResponse(List.of(
                new BrapiQuoteResponse.Result("PETR4", new BrapiQuoteResponse.Data(
                        "PETROBRAS PN", null, "BRL", new BigDecimal("38.50"), null, BigDecimal.ONE,
                        null, null, null, null, 100L, null, Instant.EPOCH, null)),
                new BrapiQuoteResponse.Result("INVALIDO", null),
                new BrapiQuoteResponse.Result("VALE3", new BrapiQuoteResponse.Data(
                        "VALE ON", null, "BRL", new BigDecimal("62.10"), null, BigDecimal.ZERO,
                        null, null, null, null, 200L, null, Instant.EPOCH, null))));

        when(brapiClient.buscarCotacoes("PETR4,VALE3")).thenReturn(response);

        List<CotacaoResponse> cotacoes = service.listar("vale3,PETR4,vale3");

        verify(brapiClient).buscarCotacoes("PETR4,VALE3");
        assertThat(cotacoes).extracting(CotacaoResponse::ticker).containsExactly("PETR4", "VALE3");
    }

    @Test
    void deveLancarExcecaoQuandoRespostaDeCotacoesForNulaOuSemDados() {
        when(brapiClient.buscarCotacoes("XXXX9")).thenReturn(new BrapiQuoteResponse(List.of(
                new BrapiQuoteResponse.Result("XXXX9", null))));

        assertThatThrownBy(() -> service.buscar("XXXX9"))
                .isInstanceOf(CotacaoNaoEncontradaException.class)
                .hasMessageContaining("XXXX9");
    }

    @Test
    void deveBuscarHistoricoConvertendoTimestampUnixParaInstant() {
        long epoch = 1_717_113_600L;
        BrapiHistoricalResponse response = new BrapiHistoricalResponse(List.of(
                new BrapiHistoricalResponse.Result(
                        "PETR4",
                        "BRL",
                        new BrapiHistoricalResponse.Data(List.of(
                                new BrapiHistoricalResponse.PricePoint(
                                        epoch,
                                        new BigDecimal("37.20"),
                                        new BigDecimal("37.85"),
                                        new BigDecimal("37.10"),
                                        new BigDecimal("37.60"),
                                        new BigDecimal("36.10"),
                                        45_890_200L))))));

        when(brapiClient.buscarHistorico("PETR4", "1mo", "1d")).thenReturn(response);

        HistoricoPrecoResponse historico = service.buscarHistorico("petr4", "1mo", "1d");

        assertThat(historico.ticker()).isEqualTo("PETR4");
        assertThat(historico.moeda()).isEqualTo("BRL");
        assertThat(historico.range()).isEqualTo("1mo");
        assertThat(historico.interval()).isEqualTo("1d");
        assertThat(historico.precos()).hasSize(1);
        assertThat(historico.precos().getFirst().dataHora()).isEqualTo(Instant.ofEpochSecond(epoch));
        assertThat(historico.precos().getFirst().fechamentoAjustado()).isEqualByComparingTo("36.10");
    }

    @Test
    void deveLancarExcecaoQuandoHistoricoEstiverVazio() {
        when(brapiClient.buscarHistorico("PETR4", "1mo", "1d"))
                .thenReturn(new BrapiHistoricalResponse(List.of(
                        new BrapiHistoricalResponse.Result("PETR4", "BRL", new BrapiHistoricalResponse.Data(List.of())))));

        assertThatThrownBy(() -> service.buscarHistorico("PETR4", "1mo", "1d"))
                .isInstanceOf(CotacaoNaoEncontradaException.class);
    }

    @Test
    void deveBuscarDividendosMapeandoProventos() {
        Instant pagamento = Instant.parse("2026-10-01T03:00:00Z");
        Instant dataCom = Instant.parse("2026-08-31T03:00:00Z");
        BrapiDividendsResponse response = new BrapiDividendsResponse(List.of(
                new BrapiDividendsResponse.Result(
                        "ITSA4",
                        new BrapiDividendsResponse.Data(List.of(
                                new BrapiDividendsResponse.CashDividend(
                                        "BRITSAACNPR7",
                                        pagamento,
                                        new BigDecimal("0.024242"),
                                        "2T2026",
                                        null,
                                        "BRITSAACNPR7",
                                        "JCP",
                                        dataCom))))));

        when(brapiClient.buscarDividendos("ITSA4")).thenReturn(response);

        DividendoResponse dividendos = service.buscarDividendos("itsa4");

        assertThat(dividendos.ticker()).isEqualTo("ITSA4");
        assertThat(dividendos.proventos()).hasSize(1);
        assertThat(dividendos.proventos().getFirst().tipo()).isEqualTo("JCP");
        assertThat(dividendos.proventos().getFirst().valor()).isEqualByComparingTo("0.024242");
        assertThat(dividendos.proventos().getFirst().dataPagamento()).isEqualTo(pagamento);
        assertThat(dividendos.proventos().getFirst().dataCom()).isEqualTo(dataCom);
    }

    @Test
    void deveRetornarListaVaziaQuandoAtivoNaoTiverDividendos() {
        when(brapiClient.buscarDividendos("MGLU3"))
                .thenReturn(new BrapiDividendsResponse(List.of(
                        new BrapiDividendsResponse.Result("MGLU3", new BrapiDividendsResponse.Data(null)))));

        DividendoResponse dividendos = service.buscarDividendos("MGLU3");

        assertThat(dividendos.ticker()).isEqualTo("MGLU3");
        assertThat(dividendos.proventos()).isEmpty();
    }

    @Test
    void deveNormalizarSimbolosOrdenandoERemovendoDuplicatas() {
        assertThat(CotacaoService.normalizarSimbolos("vale3, petr4,VALE3,itub4,^bvsp,ifix.sa"))
                .isEqualTo("IFIX.SA,ITUB4,PETR4,VALE3,^BVSP");
    }

    @Test
    void deveEncaminharCombinacaoDePeriodoSemAplicarRestricaoLocalNaoDocumentada() {
        when(brapiClient.buscarHistorico("PETR4", "1mo", "1m")).thenReturn(null);

        assertThatThrownBy(() -> service.buscarHistorico("PETR4", "1mo", "1m"))
                .isInstanceOf(CotacaoNaoEncontradaException.class);

        verify(brapiClient).buscarHistorico("PETR4", "1mo", "1m");
    }
}
