package com.joao.toolschallenger.api.pagamento.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record FormaPagamentoRequest(
        @Schema(description = "Forma de pagamento", example = "AVISTA",
                allowableValues = {"AVISTA", "PARCELADO LOJA", "PARCELADO EMISSOR"})
        @NotBlank(message = "tipo é obrigatório")
        @Pattern(regexp = "AVISTA|PARCELADO LOJA|PARCELADO EMISSOR",
                message = "tipo deve ser AVISTA, PARCELADO LOJA ou PARCELADO EMISSOR")
        String tipo,

        @Schema(description = "Quantidade de parcelas (AVISTA: 1; parcelados: 2 ou mais)", example = "1")
        @NotBlank(message = "parcelas é obrigatório")
        @Pattern(regexp = "[1-9]\\d{0,8}",
                message = "parcelas deve ser um número inteiro positivo, ex.: 1")
        String parcelas) {
}
