CREATE TABLE transacao (
    id                 BIGSERIAL      PRIMARY KEY,
    id_transacao       VARCHAR(64)    NOT NULL,
    cartao             VARCHAR(19)    NOT NULL,
    valor              NUMERIC(15, 2) NOT NULL,
    data_hora          TIMESTAMP      NOT NULL,
    estabelecimento    VARCHAR(255)   NOT NULL,
    nsu                VARCHAR(10),
    codigo_autorizacao VARCHAR(9),
    status             VARCHAR(20)    NOT NULL,
    tipo_pagamento     VARCHAR(20)    NOT NULL,
    parcelas           INTEGER        NOT NULL,
    data_estorno       TIMESTAMP,
    version            BIGINT         NOT NULL DEFAULT 0,

    CONSTRAINT uk_transacao_id_transacao UNIQUE (id_transacao),
    CONSTRAINT ck_transacao_valor CHECK (valor > 0),
    CONSTRAINT ck_transacao_parcelas CHECK (parcelas >= 1),
    CONSTRAINT ck_transacao_status CHECK (status IN ('AUTORIZADO', 'NEGADO', 'CANCELADO')),
    CONSTRAINT ck_transacao_tipo_pagamento CHECK (tipo_pagamento IN ('AVISTA', 'PARCELADO_LOJA', 'PARCELADO_EMISSOR')),
    CONSTRAINT ck_transacao_data_estorno CHECK (
        (status = 'CANCELADO' AND data_estorno IS NOT NULL)
        OR (status <> 'CANCELADO' AND data_estorno IS NULL)
    )
);
