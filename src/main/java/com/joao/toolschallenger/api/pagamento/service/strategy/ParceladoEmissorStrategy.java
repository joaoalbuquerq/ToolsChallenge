package com.joao.toolschallenger.api.pagamento.service.strategy;

import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import org.springframework.stereotype.Component;

@Component
public class ParceladoEmissorStrategy extends ParceladoStrategy {

    @Override
    public TipoPagamento tipo() {
        return TipoPagamento.PARCELADO_EMISSOR;
    }
}
