package com.joao.toolschallenger.api.pagamento.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record FormaPagamentoRequest(
        @NotBlank(message = "tipo é obrigatório")
        @Pattern(regexp = "AVISTA|PARCELADO LOJA|PARCELADO EMISSOR",
                message = "tipo deve ser AVISTA, PARCELADO LOJA ou PARCELADO EMISSOR")
        String tipo,

        @NotBlank(message = "parcelas é obrigatório")
        @Pattern(regexp = "[1-9]\\d{0,8}",
                message = "parcelas deve ser um número inteiro positivo, ex.: 1")
        String parcelas) {
}
