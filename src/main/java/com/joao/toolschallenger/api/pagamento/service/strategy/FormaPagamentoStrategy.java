package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;

public interface FormaPagamentoStrategy {

    TipoPagamento tipo();

    void validarParcelas(int parcelas);
}
