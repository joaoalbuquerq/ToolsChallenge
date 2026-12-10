package com.joao.toolschallenger.api.pagamento.api.dto.response;

public record TransacaoResponse(
        String cartao,
        String id,
        DescricaoResponse descricao,
        FormaPagamentoResponse formaPagamento) {
}
