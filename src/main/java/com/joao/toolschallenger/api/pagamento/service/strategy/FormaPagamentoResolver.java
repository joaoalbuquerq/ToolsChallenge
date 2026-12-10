package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class FormaPagamentoResolver {

    private final Map<TipoPagamento, FormaPagamentoStrategy> estrategias = new EnumMap<>(TipoPagamento.class);

    public FormaPagamentoResolver(List<FormaPagamentoStrategy> estrategias) {
        for (FormaPagamentoStrategy estrategia : estrategias) {
            FormaPagamentoStrategy anterior = this.estrategias.put(estrategia.tipo(), estrategia);
            if (anterior != null) {
                throw new IllegalStateException("Mais de uma estratégia para " + estrategia.tipo() + ": "
                        + anterior.getClass().getSimpleName() + " e " + estrategia.getClass().getSimpleName());
            }
        }
        Set<TipoPagamento> faltantes = EnumSet.allOf(TipoPagamento.class);
        faltantes.removeAll(this.estrategias.keySet());
        if (!faltantes.isEmpty()) {
            throw new IllegalStateException("Sem estratégia para os tipos de pagamento: " + faltantes);
        }
    }

    public FormaPagamentoStrategy resolver(TipoPagamento tipo) {
        return estrategias.get(tipo);
    }
}
