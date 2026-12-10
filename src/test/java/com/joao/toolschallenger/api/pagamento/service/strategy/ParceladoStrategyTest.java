package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** PARCELADO_LOJA e PARCELADO_EMISSOR compartilham a mesma regra (ParceladoStrategy). */
class ParceladoStrategyTest {

    private static Stream<Arguments> parcelados(int... parcelas) {
        return Stream.of(new ParceladoLojaStrategy(), new ParceladoEmissorStrategy())
                .flatMap(strategy -> Arrays.stream(parcelas)
                        .mapToObj(quantidade -> Arguments.of(strategy, quantidade)));
    }

    static Stream<Arguments> parcelasValidas() {
        return parcelados(2, 12);
    }

    static Stream<Arguments> parcelasInvalidas() {
        return parcelados(1, 0);
    }

    @Test
    void deveRetornarTipoCorretoAoConsultarTipo() {
        assertThat(new ParceladoLojaStrategy().tipo()).isEqualTo(TipoPagamento.PARCELADO_LOJA);
        assertThat(new ParceladoEmissorStrategy().tipo()).isEqualTo(TipoPagamento.PARCELADO_EMISSOR);
    }

    @ParameterizedTest(name = "{0} com {1} parcelas")
    @MethodSource("parcelasValidas")
    void deveAceitarDuasOuMaisParcelasAoValidar(ParceladoStrategy strategy, int parcelas) {
        assertThatCode(() -> strategy.validarParcelas(parcelas)).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} com {1} parcelas")
    @MethodSource("parcelasInvalidas")
    void deveRejeitarMenosDeDuasParcelasAoValidar(ParceladoStrategy strategy, int parcelas) {
        assertThatThrownBy(() -> strategy.validarParcelas(parcelas))
                .isInstanceOf(ParcelasInvalidasException.class)
                .hasMessage("Pagamento " + strategy.tipo().getDescricao() + " deve ter 2 ou mais parcelas, mas recebeu " + parcelas);
    }
}
