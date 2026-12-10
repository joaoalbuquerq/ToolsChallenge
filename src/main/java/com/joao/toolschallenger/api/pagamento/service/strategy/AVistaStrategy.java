package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;
import org.springframework.stereotype.Component;

@Component
public class AVistaStrategy implements FormaPagamentoStrategy {

    @Override
    public TipoPagamento tipo() {
        return TipoPagamento.AVISTA;
    }

    @Override
    public void validarParcelas(int parcelas) {
        if (parcelas != 1) {
            throw new ParcelasInvalidasException(tipo(), "exatamente 1 parcela", parcelas);
        }
    }
}
