package com.joao.toolschallenger.api.pagamento.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Requisição de pagamento")
public record PagamentoRequest(
        @NotNull(message = "transacao é obrigatória")
        @Valid
        TransacaoRequest transacao) {
}
