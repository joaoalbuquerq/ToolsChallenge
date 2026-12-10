package com.joao.toolschallenger.api.pagamento.repository;

import com.joao.toolschallenger.api.TestcontainersConfiguration;
import com.joao.toolschallenger.api.pagamento.domain.StatusTransacao;
import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class TransacaoRepositoryTest {

    private static final LocalDateTime DATA_HORA = LocalDateTime.of(2021, 5, 1, 18, 30);
    private static final LocalDateTime DATA_ESTORNO = LocalDateTime.of(2021, 5, 2, 10, 0);

    @Autowired
    private TransacaoRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private static Transacao transacaoAutorizada(String idTransacao) {
        return new Transacao(idTransacao, "4444********1234", new BigDecimal("500.50"), DATA_HORA,
                "PetShop Mundo cão", "1234567890", "147258369",
                StatusTransacao.AUTORIZADO, TipoPagamento.PARCELADO_LOJA, 3);
    }

    @Test
    void deveEncontrarTransacaoPersistidaAoBuscarPorIdTransacao() {
        repository.saveAndFlush(transacaoAutorizada("100023568900001"));
        entityManager.clear();

        Transacao encontrada = repository.findByIdTransacao("100023568900001").orElseThrow();

        assertThat(encontrada.getId()).isNotNull();
        assertThat(encontrada.getCartao()).isEqualTo("4444********1234");
        assertThat(encontrada.getValor()).isEqualTo(new BigDecimal("500.50"));
        assertThat(encontrada.getDataHora()).isEqualTo(DATA_HORA);
        assertThat(encontrada.getEstabelecimento()).isEqualTo("PetShop Mundo cão");
        assertThat(encontrada.getNsu()).isEqualTo("1234567890");
        assertThat(encontrada.getCodigoAutorizacao()).isEqualTo("147258369");
        assertThat(encontrada.getStatus()).isEqualTo(StatusTransacao.AUTORIZADO);
        assertThat(encontrada.getTipoPagamento()).isEqualTo(TipoPagamento.PARCELADO_LOJA);
        assertThat(encontrada.getParcelas()).isEqualTo(3);
        assertThat(encontrada.getDataEstorno()).isNull();
        assertThat(encontrada.getVersion()).isZero();
    }

    @Test
    void deveRetornarVazioAoBuscarIdTransacaoInexistente() {
        assertThat(repository.findByIdTransacao("inexistente")).isEmpty();
    }

    @Test
    void deveRejeitarIdTransacaoDuplicadoAoSalvar() {
        repository.saveAndFlush(transacaoAutorizada("100023568900001"));

        assertThatThrownBy(() -> repository.saveAndFlush(transacaoAutorizada("100023568900001")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void devePersistirCancelamentoEIncrementarVersionAoEstornar() {
        repository.saveAndFlush(transacaoAutorizada("100023568900001"));
        entityManager.clear();

        Transacao transacao = repository.findByIdTransacao("100023568900001").orElseThrow();
        transacao.estornar(DATA_ESTORNO);
        repository.flush();
        entityManager.clear();

        Transacao estornada = repository.findByIdTransacao("100023568900001").orElseThrow();
        assertThat(estornada.getStatus()).isEqualTo(StatusTransacao.CANCELADO);
        assertThat(estornada.getDataEstorno()).isEqualTo(DATA_ESTORNO);
        assertThat(estornada.getVersion()).isEqualTo(1L);
    }
}
