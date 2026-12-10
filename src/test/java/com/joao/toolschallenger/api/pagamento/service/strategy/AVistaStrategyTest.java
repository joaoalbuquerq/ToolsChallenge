package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AVistaStrategyTest {

    private final AVistaStrategy strategy = new AVistaStrategy();

    @Test
    void deveRetornarTipoAvistaAoConsultarTipo() {
        assertThat(strategy.tipo()).isEqualTo(TipoPagamento.AVISTA);
    }

    @Test
    void deveAceitarUmaParcelaAoValidar() {
        assertThatCode(() -> strategy.validarParcelas(1)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 2})
    void deveRejeitarQuantidadeDiferenteDeUmaAoValidar(int parcelas) {
        assertThatThrownBy(() -> strategy.validarParcelas(parcelas))
                .isInstanceOf(ParcelasInvalidasException.class)
                .hasMessage("Pagamento AVISTA deve ter exatamente 1 parcela, mas recebeu " + parcelas);
    }
}
