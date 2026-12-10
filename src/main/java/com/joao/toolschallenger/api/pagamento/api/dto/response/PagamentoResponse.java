package com.joao.toolschallenger.api.pagamento.api.dto.response;

/** Resposta única para pagamento, consulta e estorno (mesmo formato JSON do desafio). */
public record PagamentoResponse(TransacaoResponse transacao) {
}
