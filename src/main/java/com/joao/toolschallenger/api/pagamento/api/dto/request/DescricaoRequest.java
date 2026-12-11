package com.joao.toolschallenger.api.pagamento.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DescricaoRequest(
        @Schema(description = "Valor com 2 casas decimais", example = "500.50")
        @NotBlank(message = "valor é obrigatório")
        @Pattern(regexp = "\\d{1,13}\\.\\d{2}",
                message = "valor deve ter até 13 dígitos inteiros e exatamente 2 decimais separados por ponto, ex.: 500.50")
        @DecimalMin(value = "0.01", message = "valor deve ser maior que zero")
        String valor,

        @Schema(description = "Data e hora da transação (dd/MM/yyyy HH:mm:ss)", example = "01/05/2021 18:30:00")
        @NotBlank(message = "dataHora é obrigatória")
        @Pattern(regexp = "\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}:\\d{2}",
                message = "dataHora deve estar no formato dd/MM/yyyy HH:mm:ss, ex.: 01/05/2021 18:30:00")
        String dataHora,

        @Schema(description = "Nome do estabelecimento", example = "PetShop Mundo cão")
        @NotBlank(message = "estabelecimento é obrigatório")
        @Size(max = 255, message = "estabelecimento deve ter no máximo 255 caracteres")
        String estabelecimento) {
}
