package com.joao.toolschallenger.api.pagamento.domain;

import com.joao.toolschallenger.api.pagamento.exception.EstornoNaoPermitidoException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransacaoTest {

    private static final String ID_TRANSACAO = "100023568900001";
    private static final LocalDateTime DATA_HORA = LocalDateTime.of(2021, 5, 1, 18, 30);
    private static final LocalDateTime DATA_ESTORNO = LocalDateTime.of(2021, 5, 2, 10, 0);

    private static Transacao transacaoComStatus(StatusTransacao status) {
        return new Transacao(ID_TRANSACAO, "4444********1234", new BigDecimal("500.50"), DATA_HORA,
                "PetShop Mundo cão", "1234567890", "147258369", status, TipoPagamento.AVISTA, 1);
    }

    @Test
    void devePreencherCamposAoCriarTransacao() {
        Transacao transacao = transacaoComStatus(StatusTransacao.AUTORIZADO);

        assertThat(transacao.getIdTransacao()).isEqualTo(ID_TRANSACAO);
        assertThat(transacao.getCartao()).isEqualTo("4444********1234");
        assertThat(transacao.getValor()).isEqualByComparingTo("500.50");
        assertThat(transacao.getDataHora()).isEqualTo(DATA_HORA);
        assertThat(transacao.getEstabelecimento()).isEqualTo("PetShop Mundo cão");
        assertThat(transacao.getNsu()).isEqualTo("1234567890");
        assertThat(transacao.getCodigoAutorizacao()).isEqualTo("147258369");
        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.AUTORIZADO);
        assertThat(transacao.getTipoPagamento()).isEqualTo(TipoPagamento.AVISTA);
        assertThat(transacao.getParcelas()).isEqualTo(1);
        assertThat(transacao.getId()).isNull();
        assertThat(transacao.getVersion()).isNull();
        assertThat(transacao.getDataEstorno()).isNull();
    }

    @Test
    void deveCancelarTransacaoAutorizadaAoEstornar() {
        Transacao transacao = transacaoComStatus(StatusTransacao.AUTORIZADO);

        transacao.estornar(DATA_ESTORNO);

        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.CANCELADO);
        assertThat(transacao.getDataEstorno()).isEqualTo(DATA_ESTORNO);
    }

    @Test
    void deveLancarExcecaoAoEstornarTransacaoJaCancelada() {
        Transacao transacao = transacaoComStatus(StatusTransacao.AUTORIZADO);
        transacao.estornar(DATA_ESTORNO);

        assertThatThrownBy(() -> transacao.estornar(DATA_ESTORNO.plusHours(1)))
                .isInstanceOf(EstornoNaoPermitidoException.class)
                .hasMessageContaining(ID_TRANSACAO)
                .hasMessageContaining("já foi cancelada");
        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.CANCELADO);
        assertThat(transacao.getDataEstorno()).isEqualTo(DATA_ESTORNO);
    }

    @Test
    void deveLancarExcecaoAoEstornarTransacaoNegada() {
        Transacao transacao = transacaoComStatus(StatusTransacao.NEGADO);

        assertThatThrownBy(() -> transacao.estornar(DATA_ESTORNO))
                .isInstanceOf(EstornoNaoPermitidoException.class)
                .hasMessageContaining(ID_TRANSACAO)
                .hasMessageContaining("foi negada");
        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.NEGADO);
        assertThat(transacao.getDataEstorno()).isNull();
    }

    @Test
    void deveLancarNullPointerExceptionAoEstornarComDataNula() {
        Transacao transacao = transacaoComStatus(StatusTransacao.AUTORIZADO);

        assertThatThrownBy(() -> transacao.estornar(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("dataEstorno");
        assertThat(transacao.getStatus()).isEqualTo(StatusTransacao.AUTORIZADO);
        assertThat(transacao.getDataEstorno()).isNull();
    }
}
