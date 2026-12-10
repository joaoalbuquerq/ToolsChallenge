package com.joao.toolschallenger.api.pagamento.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TipoPagamentoTest {

    @ParameterizedTest
    @CsvSource({
            "AVISTA, AVISTA",
            "PARCELADO LOJA, PARCELADO_LOJA",
            "PARCELADO EMISSOR, PARCELADO_EMISSOR"
    })
    void deveConverterNosDoisSentidosAoUsarDescricao(String descricao, TipoPagamento tipo) {
        assertThat(TipoPagamento.fromDescricao(descricao)).isEqualTo(tipo);
        assertThat(tipo.getDescricao()).isEqualTo(descricao);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"PARCELADO_LOJA", "avista", "BOLETO"})
    void deveLancarExcecaoAoConverterDescricaoDesconhecida(String descricao) {
        assertThatThrownBy(() -> TipoPagamento.fromDescricao(descricao))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Tipo de pagamento desconhecido: " + descricao);
    }
}
