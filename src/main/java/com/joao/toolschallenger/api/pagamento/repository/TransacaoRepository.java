package com.joao.toolschallenger.api.pagamento.repository;

import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    Optional<Transacao> findByIdTransacao(String idTransacao);
}
