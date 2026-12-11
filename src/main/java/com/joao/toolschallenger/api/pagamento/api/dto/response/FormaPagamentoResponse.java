package com.joao.toolschallenger.api.pagamento.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record FormaPagamentoResponse(
        @Schema(example = "AVISTA", allowableValues = {"AVISTA", "PARCELADO LOJA", "PARCELADO EMISSOR"}) String tipo,
        @Schema(example = "1") String parcelas) {
}
