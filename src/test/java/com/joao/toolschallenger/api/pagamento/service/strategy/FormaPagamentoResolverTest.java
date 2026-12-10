package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FormaPagamentoResolverTest {

    @Test
    void deveResolverEstrategiaCorretaAoInformarCadaTipo() {
        AVistaStrategy avista = new AVistaStrategy();
        ParceladoLojaStrategy parceladoLoja = new ParceladoLojaStrategy();
        ParceladoEmissorStrategy parceladoEmissor = new ParceladoEmissorStrategy();

        FormaPagamentoResolver resolver = new FormaPagamentoResolver(List.of(avista, parceladoLoja, parceladoEmissor));

        assertThat(resolver.resolver(TipoPagamento.AVISTA)).isSameAs(avista);
        assertThat(resolver.resolver(TipoPagamento.PARCELADO_LOJA)).isSameAs(parceladoLoja);
        assertThat(resolver.resolver(TipoPagamento.PARCELADO_EMISSOR)).isSameAs(parceladoEmissor);
    }

    @Test
    void deveFalharAoCriarSemEstrategiaParaAlgumTipo() {
        List<FormaPagamentoStrategy> incompletas = List.of(new AVistaStrategy(), new ParceladoLojaStrategy());

        assertThatThrownBy(() -> new FormaPagamentoResolver(incompletas))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PARCELADO_EMISSOR")
                .hasMessageNotContaining("PARCELADO_LOJA");
    }

    @Test
    void deveFalharAoCriarComDuasEstrategiasParaOMesmoTipo() {
        List<FormaPagamentoStrategy> duplicadas = List.of(
                new AVistaStrategy(), new AVistaStrategy(),
                new ParceladoLojaStrategy(), new ParceladoEmissorStrategy());

        assertThatThrownBy(() -> new FormaPagamentoResolver(duplicadas))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AVISTA");
    }
}
