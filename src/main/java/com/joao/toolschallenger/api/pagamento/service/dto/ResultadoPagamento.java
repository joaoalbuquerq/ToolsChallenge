package com.joao.toolschallenger.api.pagamento.service.dto;

import com.joao.toolschallenger.api.pagamento.domain.Transacao;

/**
 * Resultado de {@link com.joao.toolschallenger.api.pagamento.service.PagamentoService#pagar}: {@code criada} é false quando o
 * idTransacao já existia e a transação original foi devolvida (idempotência).
 */
public record ResultadoPagamento(Transacao transacao, boolean criada) {
}
