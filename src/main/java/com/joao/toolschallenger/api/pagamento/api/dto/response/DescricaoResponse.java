package com.joao.toolschallenger.api.pagamento.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record DescricaoResponse(
        @Schema(example = "500.50") String valor,
        @Schema(example = "01/05/2021 18:30:00") String dataHora,
        @Schema(example = "PetShop Mundo cão") String estabelecimento,
        @Schema(description = "NSU gerado na autorização (10 dígitos)", example = "1234567890") String nsu,
        @Schema(description = "Código de autorização (9 dígitos)", example = "147258369") String codigoAutorizacao,
        @Schema(example = "AUTORIZADO", allowableValues = {"AUTORIZADO", "NEGADO", "CANCELADO"}) String status) {
}
