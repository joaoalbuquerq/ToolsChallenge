package com.joao.toolschallenger.api.pagamento.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TransacaoRequest(
        @Schema(description = "Cartão mascarado", example = "4444********1234")
        @NotBlank(message = "cartao é obrigatório")
        @Pattern(regexp = "\\d{4}\\*{8}\\d{4}",
                message = "cartao deve estar mascarado no formato 4444********1234 (4 dígitos, 8 asteriscos, 4 dígitos)")
        String cartao,

        @Schema(description = "Id da transação gerado pelo cliente (chave de idempotência)", example = "100023568900001")
        @NotBlank(message = "id é obrigatório")
        @Size(max = 64, message = "id deve ter no máximo 64 caracteres")
        String id,

        @NotNull(message = "descricao é obrigatória")
        @Valid
        DescricaoRequest descricao,

        @NotNull(message = "formaPagamento é obrigatória")
        @Valid
        FormaPagamentoRequest formaPagamento) {
}
