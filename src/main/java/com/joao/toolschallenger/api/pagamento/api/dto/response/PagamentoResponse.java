package com.joao.toolschallenger.api.pagamento.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

/** Resposta única para pagamento, consulta e estorno (mesmo formato JSON do desafio). */
@Schema(description = "Resposta de pagamento, consulta e estorno")
public record PagamentoResponse(TransacaoResponse transacao) {
}
