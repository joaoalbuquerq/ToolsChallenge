package com.joao.toolschallenger.api.pagamento.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record TransacaoResponse(
        @Schema(description = "Cartão mascarado", example = "4444********1234")
        String cartao,
        @Schema(description = "Id da transação", example = "100023568900001")
        String id,
        DescricaoResponse descricao,
        FormaPagamentoResponse formaPagamento) {
}
