package com.joao.toolschallenger.api.pagamento.service.dto;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record NovoPagamento(
        String idTransacao,
        String cartao,
        BigDecimal valor,
        LocalDateTime dataHora,
        String estabelecimento,
        TipoPagamento tipoPagamento,
        int parcelas) {
}
