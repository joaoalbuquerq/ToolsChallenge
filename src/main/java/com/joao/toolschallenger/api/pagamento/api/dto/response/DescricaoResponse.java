package com.joao.toolschallenger.api.pagamento.api.dto.response;

public record DescricaoResponse(
        String valor,
        String dataHora,
        String estabelecimento,
        String nsu,
        String codigoAutorizacao,
        String status) {
}
