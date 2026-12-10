package com.joao.toolschallenger.api.pagamento.service;

import com.joao.toolschallenger.api.pagamento.domain.StatusTransacao;
import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import com.joao.toolschallenger.api.pagamento.exception.TransacaoNaoEncontradaException;
import com.joao.toolschallenger.api.pagamento.repository.TransacaoRepository;
import com.joao.toolschallenger.api.pagamento.service.dto.NovoPagamento;
import com.joao.toolschallenger.api.pagamento.service.dto.ResultadoPagamento;
import com.joao.toolschallenger.api.pagamento.service.strategy.FormaPagamentoResolver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class PagamentoService {

    private static final long LIMITE_NSU = 10_000_000_000L;           // 10 dígitos
    private static final long LIMITE_CODIGO_AUTORIZACAO = 1_000_000_000L; // 9 dígitos

    private final TransacaoRepository repository;
    private final FormaPagamentoResolver formaPagamentoResolver;
    private final Clock clock;

    public PagamentoService(TransacaoRepository repository, FormaPagamentoResolver formaPagamentoResolver,
                            Clock clock) {
        this.repository = repository;
        this.formaPagamentoResolver = formaPagamentoResolver;
        this.clock = clock;
    }

    @Transactional
    public ResultadoPagamento pagar(NovoPagamento pagamento) {
        return repository.findByIdTransacao(pagamento.idTransacao())
                .map(existente -> new ResultadoPagamento(existente, false))
                .orElseGet(() -> new ResultadoPagamento(autorizar(pagamento), true));
    }

    @Transactional
    public Transacao estornar(String idTransacao) {
        Transacao transacao = buscarPorId(idTransacao);
        transacao.estornar(LocalDateTime.now(clock));
        return transacao;
    }

    @Transactional(readOnly = true)
    public Transacao buscarPorId(String idTransacao) {
        return repository.findByIdTransacao(idTransacao)
                .orElseThrow(() -> new TransacaoNaoEncontradaException(idTransacao));
    }

    @Transactional(readOnly = true)
    public Page<Transacao> listar(Pageable pageable) {
        return repository.findAll(pageable);
    }

    private Transacao autorizar(NovoPagamento pagamento) {
        formaPagamentoResolver.resolver(pagamento.tipoPagamento()).validarParcelas(pagamento.parcelas());

        Transacao transacao = new Transacao(
                pagamento.idTransacao(),
                pagamento.cartao(),
                pagamento.valor(),
                pagamento.dataHora(),
                pagamento.estabelecimento(),
                gerarDigitos(LIMITE_NSU, 10),
                gerarDigitos(LIMITE_CODIGO_AUTORIZACAO, 9),
                StatusTransacao.AUTORIZADO,
                pagamento.tipoPagamento(),
                pagamento.parcelas());
        return repository.save(transacao);
    }

    private static String gerarDigitos(long limite, int tamanho) {
        return String.format("%0" + tamanho + "d", ThreadLocalRandom.current().nextLong(limite));
    }
}
