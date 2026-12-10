package com.joao.toolschallenger.api.pagamento.exception;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;

public class ParcelasInvalidasException extends RuntimeException {

    public ParcelasInvalidasException(TipoPagamento tipo, String parcelasExigidas, int parcelasRecebidas) {
        super("Pagamento " + tipo.getDescricao() + " deve ter " + parcelasExigidas + ", mas recebeu " + parcelasRecebidas);
    }
}
