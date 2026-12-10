package com.joao.toolschallenger.api.pagamento.exception;

public class TransacaoNaoEncontradaException extends RuntimeException {

    public TransacaoNaoEncontradaException(String idTransacao) {
        super("Transação não encontrada: " + idTransacao);
    }
}
