package com.joao.toolschallenger.api.pagamento.exception;

import com.joao.toolschallenger.api.pagamento.domain.StatusTransacao;

public class EstornoNaoPermitidoException extends RuntimeException {

    public EstornoNaoPermitidoException(String idTransacao, StatusTransacao status) {
        super("Estorno não permitido para a transação " + idTransacao + ": " + motivo(status));
    }

    private static String motivo(StatusTransacao status) {
        return switch (status) {
            case CANCELADO -> "a transação já foi cancelada";
            case NEGADO -> "a transação foi negada";
            case AUTORIZADO -> "a transação está autorizada";
        };
    }
}
