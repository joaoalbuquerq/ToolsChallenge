package com.joao.toolschallenger.api.pagamento.api.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record PagamentoRequest(
        @NotNull(message = "transacao é obrigatória")
        @Valid
        TransacaoRequest transacao) {
}
