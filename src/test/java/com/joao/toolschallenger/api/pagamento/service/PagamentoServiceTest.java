package com.joao.toolschallenger.api.pagamento.service;

import com.joao.toolschallenger.api.pagamento.domain.StatusTransacao;
import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import com.joao.toolschallenger.api.pagamento.exception.EstornoNaoPermitidoException;
import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;
import com.joao.toolschallenger.api.pagamento.exception.TransacaoNaoEncontradaException;
import com.joao.toolschallenger.api.pagamento.repository.TransacaoRepository;
import com.joao.toolschallenger.api.pagamento.service.dto.NovoPagamento;
import com.joao.toolschallenger.api.pagamento.service.dto.ResultadoPagamento;
import com.joao.toolschallenger.api.pagamento.service.strategy.AVistaStrategy;
import com.joao.toolschallenger.api.pagamento.service.strategy.FormaPagamentoResolver;
import com.joao.toolschallenger.api.pagamento.service.strategy.ParceladoEmissorStrategy;
import com.joao.toolschallenger.api.pagamento.service.strategy.ParceladoLojaStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagamentoServiceTest {

    private static final String ID_TRANSACAO = "100023568900001";
    private static final LocalDateTime DATA_HORA = LocalDateTime.of(2021, 5, 1, 18, 30);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2021-05-02T13:00:00Z"), ZoneId.of("America/Sao_Paulo"));

    @Mock
    private TransacaoRepository repository;

    private PagamentoService service;

    @BeforeEach
    void setUp() {
        FormaPagamentoResolver resolver = new FormaPagamentoResolver(List.of(
                new AVistaStrategy(), new ParceladoLojaStrategy(), new ParceladoEmissorStrategy()));
        service = new PagamentoService(repository, resolver, CLOCK);
    }

    private static NovoPagamento novoPagamento(TipoPagamento tipo, int parcelas) {
        return new NovoPagamento(ID_TRANSACAO, "4444********1234", new BigDecimal("500.50"), DATA_HORA,
                "PetShop Mundo cão", tipo, parcelas);
    }

    private static Transacao transacaoExistente() {
        return new Transacao(ID_TRANSACAO, "4444********1234", new BigDecimal("500.50"), DATA_HORA,
                "PetShop Mundo cão", "1234567890", "147258369",
                StatusTransacao.AUTORIZADO, TipoPagamento.AVISTA, 1);
    }

    @Test
    void deveCriarTransacaoAutorizadaAoPagarComIdNovo() {
        when(repository.findByIdTransacao(ID_TRANSACAO)).thenReturn(Optional.empty());
        when(repository.save(any(Transacao.class))).thenAnswer(returnsFirstArg());

        ResultadoPagamento resultado = service.pagar(novoPagamento(TipoPagamento.AVISTA, 1));

        ArgumentCaptor<Transacao> captor = ArgumentCaptor.forClass(Transacao.class);
        verify(repository).save(captor.capture());
        Transacao salva = captor.getValue();

        assertThat(resultado.criada()).isTrue();
        assertThat(resultado.transacao()).isSameAs(salva);
        assertThat(salva.getIdTransacao()).isEqualTo(ID_TRANSACAO);
        assertThat(salva.getCartao()).isEqualTo("4444********1234");
        assertThat(salva.getValor()).isEqualByComparingTo("500.50");
        assertThat(salva.getDataHora()).isEqualTo(DATA_HORA);
        assertThat(salva.getEstabelecimento()).isEqualTo("PetShop Mundo cão");
        assertThat(salva.getTipoPagamento()).isEqualTo(TipoPagamento.AVISTA);
        assertThat(salva.getParcelas()).isEqualTo(1);
        assertThat(salva.getStatus()).isEqualTo(StatusTransacao.AUTORIZADO);
        assertThat(salva.getNsu()).matches("\\d{10}");
        assertThat(salva.getCodigoAutorizacao()).matches("\\d{9}");
        assertThat(salva.getDataEstorno()).isNull();
    }

    @Test
    void deveRetornarTransacaoExistenteSemSalvarAoPagarComIdRepetido() {
        Transacao existente = transacaoExistente();
        when(repository.findByIdTransacao(ID_TRANSACAO)).thenReturn(Optional.of(existente));

        ResultadoPagamento resultado = service.pagar(novoPagamento(TipoPagamento.PARCELADO_LOJA, 3));

        assertThat(resultado.criada()).isFalse();
        assertThat(resultado.transacao()).isSameAs(existente);
        verify(repository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoSemSalvarAoPagarComParcelasInvalidas() {
        when(repository.findByIdTransacao(ID_TRANSACAO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.pagar(novoPagamento(TipoPagamento.AVISTA, 3)))
                .isInstanceOf(ParcelasInvalidasException.class)
                .hasMessageContaining("AVISTA");
        verify(repository, never()).save(any());
    }

    @Test
    void deveRetornarTransacaoAoBuscarPorIdExistente() {
        Transacao existente = transacaoExistente();
        when(repository.findByIdTransacao(ID_TRANSACAO)).thenReturn(Optional.of(existente));

        assertThat(service.buscarPorId(ID_TRANSACAO)).isSameAs(existente);
    }

    @Test
    void deveLancarExcecaoAoBuscarPorIdInexistente() {
        when(repository.findByIdTransacao("inexistente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarPorId("inexistente"))
                .isInstanceOf(TransacaoNaoEncontradaException.class)
                .hasMessage("Transação não encontrada: inexistente");
    }

    @Test
    void deveRepassarPaginacaoEDevolverPaginaAoListar() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transacao> pagina = new PageImpl<>(List.of(transacaoExistente()), pageable, 1);
        when(repository.findAll(pageable)).thenReturn(pagina);

        Page<Transacao> resultado = service.listar(pageable);

        assertThat(resultado).isSameAs(pagina);
        verify(repository).findAll(pageable);
    }

    @Test
    void deveCancelarComDataDoRelogioSemSalvarAoEstornarTransacaoAutorizada() {
        Transacao autorizada = transacaoExistente();
        when(repository.findByIdTransacao(ID_TRANSACAO)).thenReturn(Optional.of(autorizada));

        Transacao resultado = service.estornar(ID_TRANSACAO);

        assertThat(resultado).isSameAs(autorizada);
        assertThat(resultado.getStatus()).isEqualTo(StatusTransacao.CANCELADO);
        assertThat(resultado.getDataEstorno()).isEqualTo(LocalDateTime.of(2021, 5, 2, 10, 0));
        verify(repository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoAoEstornarIdInexistente() {
        when(repository.findByIdTransacao("inexistente")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.estornar("inexistente"))
                .isInstanceOf(TransacaoNaoEncontradaException.class)
                .hasMessage("Transação não encontrada: inexistente");
        verify(repository, never()).save(any());
    }

    @Test
    void devePropagarExcecaoSemAlterarAoEstornarTransacaoJaCancelada() {
        Transacao cancelada = transacaoExistente();
        LocalDateTime estornoOriginal = LocalDateTime.of(2021, 5, 1, 20, 0);
        cancelada.estornar(estornoOriginal);
        when(repository.findByIdTransacao(ID_TRANSACAO)).thenReturn(Optional.of(cancelada));

        assertThatThrownBy(() -> service.estornar(ID_TRANSACAO))
                .isInstanceOf(EstornoNaoPermitidoException.class)
                .hasMessageContaining(ID_TRANSACAO)
                .hasMessageContaining("já foi cancelada");
        assertThat(cancelada.getStatus()).isEqualTo(StatusTransacao.CANCELADO);
        assertThat(cancelada.getDataEstorno()).isEqualTo(estornoOriginal);
        verify(repository, never()).save(any());
    }
}
