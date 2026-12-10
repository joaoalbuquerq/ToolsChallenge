package com.joao.toolschallenger.api.pagamento.domain;

import java.util.Arrays;

public enum TipoPagamento {
    AVISTA("AVISTA"),
    PARCELADO_LOJA("PARCELADO LOJA"),
    PARCELADO_EMISSOR("PARCELADO EMISSOR");

    private final String descricao;

    TipoPagamento(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    public static TipoPagamento fromDescricao(String descricao) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.descricao.equals(descricao))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tipo de pagamento desconhecido: " + descricao));
    }
}
