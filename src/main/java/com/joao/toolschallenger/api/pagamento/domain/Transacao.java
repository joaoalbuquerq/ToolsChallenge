package com.joao.toolschallenger.api.pagamento.domain;

import com.joao.toolschallenger.api.pagamento.exception.EstornoNaoPermitidoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "transacao")
public class Transacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_transacao", nullable = false, unique = true, length = 64, updatable = false)
    private String idTransacao;

    @Column(name = "cartao", nullable = false, length = 19)
    private String cartao;

    @Column(name = "valor", nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Column(name = "estabelecimento", nullable = false)
    private String estabelecimento;

    @Column(name = "nsu", length = 10)
    private String nsu;

    @Column(name = "codigo_autorizacao", length = 9)
    private String codigoAutorizacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StatusTransacao status;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pagamento", nullable = false, length = 20)
    private TipoPagamento tipoPagamento;

    @Column(name = "parcelas", nullable = false)
    private Integer parcelas;

    @Column(name = "data_estorno")
    private LocalDateTime dataEstorno;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected Transacao() {
        // exigido pelo JPA
    }

    public Transacao(String idTransacao, String cartao, BigDecimal valor, LocalDateTime dataHora,
                     String estabelecimento, String nsu, String codigoAutorizacao,
                     StatusTransacao status, TipoPagamento tipoPagamento, Integer parcelas) {
        this.idTransacao = idTransacao;
        this.cartao = cartao;
        this.valor = valor;
        this.dataHora = dataHora;
        this.estabelecimento = estabelecimento;
        this.nsu = nsu;
        this.codigoAutorizacao = codigoAutorizacao;
        this.status = status;
        this.tipoPagamento = tipoPagamento;
        this.parcelas = parcelas;
    }

    public void estornar(LocalDateTime dataEstorno) {
        Objects.requireNonNull(dataEstorno, "dataEstorno é obrigatória");
        if (status != StatusTransacao.AUTORIZADO) {
            throw new EstornoNaoPermitidoException(idTransacao, status);
        }
        this.status = StatusTransacao.CANCELADO;
        this.dataEstorno = dataEstorno;
    }

    public Long getId() {
        return id;
    }

    public String getIdTransacao() {
        return idTransacao;
    }

    public String getCartao() {
        return cartao;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public String getEstabelecimento() {
        return estabelecimento;
    }

    public String getNsu() {
        return nsu;
    }

    public String getCodigoAutorizacao() {
        return codigoAutorizacao;
    }

    public StatusTransacao getStatus() {
        return status;
    }

    public TipoPagamento getTipoPagamento() {
        return tipoPagamento;
    }

    public Integer getParcelas() {
        return parcelas;
    }

    public LocalDateTime getDataEstorno() {
        return dataEstorno;
    }

    public Long getVersion() {
        return version;
    }
}
