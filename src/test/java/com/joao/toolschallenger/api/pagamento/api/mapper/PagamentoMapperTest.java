package com.joao.toolschallenger.api.pagamento.api.mapper;

import com.joao.toolschallenger.api.pagamento.api.dto.request.DescricaoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.request.FormaPagamentoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.request.PagamentoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.request.TransacaoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.response.PagamentoResponse;
import com.joao.toolschallenger.api.pagamento.api.exception.DataHoraInvalidaException;
import com.joao.toolschallenger.api.pagamento.domain.StatusTransacao;
import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import com.joao.toolschallenger.api.pagamento.service.dto.NovoPagamento;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PagamentoMapperTest {

    private final PagamentoMapper mapper = new PagamentoMapper();

    private static PagamentoRequest request(String dataHora, String tipo, String parcelas) {
        return new PagamentoRequest(new TransacaoRequest("4444********1234", "100023568900001",
                new DescricaoRequest("500.50", dataHora, "PetShop Mundo cão"),
                new FormaPagamentoRequest(tipo, parcelas)));
    }

    private static Transacao transacao(BigDecimal valor) {
        return new Transacao("100023568900001", "4444********1234", valor, LocalDateTime.of(2021, 5, 1, 18, 30),
                "PetShop Mundo cão", "1234567890", "147258369",
                StatusTransacao.AUTORIZADO, TipoPagamento.PARCELADO_LOJA, 3);
    }

    @Test
    void deveConverterTodosOsCamposAoMapearRequestDoDesafio() {
        NovoPagamento novo = mapper.toNovoPagamento(request("01/05/2021 18:30:00", "AVISTA", "1"));

        assertThat(novo.idTransacao()).isEqualTo("100023568900001");
        assertThat(novo.cartao()).isEqualTo("4444********1234");
        assertThat(novo.valor()).isEqualTo(new BigDecimal("500.50"));
        assertThat(novo.dataHora()).isEqualTo(LocalDateTime.of(2021, 5, 1, 18, 30));
        assertThat(novo.estabelecimento()).isEqualTo("PetShop Mundo cão");
        assertThat(novo.tipoPagamento()).isEqualTo(TipoPagamento.AVISTA);
        assertThat(novo.parcelas()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"PARCELADO LOJA, PARCELADO_LOJA", "PARCELADO EMISSOR, PARCELADO_EMISSOR"})
    void deveConverterDescricaoComEspacoAoMapearTipoParcelado(String descricao, TipoPagamento esperado) {
        NovoPagamento novo = mapper.toNovoPagamento(request("01/05/2021 18:30:00", descricao, "3"));

        assertThat(novo.tipoPagamento()).isEqualTo(esperado);
        assertThat(novo.parcelas()).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"31/02/2021 18:30:00", "29/02/2021 18:30:00", "01/05/2021 25:00:00"})
    void deveLancarExcecaoAoMapearDataHoraInexistente(String dataHora) {
        assertThatThrownBy(() -> mapper.toNovoPagamento(request(dataHora, "AVISTA", "1")))
                .isInstanceOf(DataHoraInvalidaException.class)
                .hasMessageContaining("'" + dataHora + "'");
    }

    @Test
    void deveAceitarVinteENoveDeFevereiroAoMapearAnoBissexto() {
        NovoPagamento novo = mapper.toNovoPagamento(request("29/02/2024 08:00:00", "AVISTA", "1"));

        assertThat(novo.dataHora()).isEqualTo(LocalDateTime.of(2024, 2, 29, 8, 0));
    }

    @Test
    void deveGerarCamposNoFormatoDoDesafioAoMapearResponse() {
        PagamentoResponse response = mapper.toResponse(transacao(new BigDecimal("500.50")));

        var transacao = response.transacao();
        assertThat(transacao.cartao()).isEqualTo("4444********1234");
        assertThat(transacao.id()).isEqualTo("100023568900001");
        assertThat(transacao.descricao().valor()).isEqualTo("500.50");
        assertThat(transacao.descricao().dataHora()).isEqualTo("01/05/2021 18:30:00");
        assertThat(transacao.descricao().estabelecimento()).isEqualTo("PetShop Mundo cão");
        assertThat(transacao.descricao().nsu()).isEqualTo("1234567890");
        assertThat(transacao.descricao().codigoAutorizacao()).isEqualTo("147258369");
        assertThat(transacao.descricao().status()).isEqualTo("AUTORIZADO");
        assertThat(transacao.formaPagamento().tipo()).isEqualTo("PARCELADO LOJA");
        assertThat(transacao.formaPagamento().parcelas()).isEqualTo("3");
    }

    @Test
    void deveCompletarDuasCasasDecimaisAoMapearValorComEscalaMenor() {
        PagamentoResponse response = mapper.toResponse(transacao(new BigDecimal("50.5")));

        assertThat(response.transacao().descricao().valor()).isEqualTo("50.50");
    }
}
