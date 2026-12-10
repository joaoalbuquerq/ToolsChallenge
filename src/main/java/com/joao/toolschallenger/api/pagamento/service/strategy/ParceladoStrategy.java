package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;

/** Regra comum aos pagamentos parcelados: no mínimo 2 parcelas. */
abstract class ParceladoStrategy implements FormaPagamentoStrategy {

    private static final int MINIMO_PARCELAS = 2;

    @Override
    public void validarParcelas(int parcelas) {
        if (parcelas < MINIMO_PARCELAS) {
            throw new ParcelasInvalidasException(tipo(), MINIMO_PARCELAS + " ou mais parcelas", parcelas);
        }
    }
}
