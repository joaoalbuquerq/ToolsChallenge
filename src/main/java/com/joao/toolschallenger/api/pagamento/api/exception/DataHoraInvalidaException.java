package com.joao.toolschallenger.api.pagamento.api.exception;

public class DataHoraInvalidaException extends RuntimeException {

    public DataHoraInvalidaException(String dataHora) {
        super("dataHora inválida: '" + dataHora + "' não é uma data/hora existente (formato dd/MM/yyyy HH:mm:ss)");
    }
}
