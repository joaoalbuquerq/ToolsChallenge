package com.joao.toolschallenger.api.pagamento.api;

import com.joao.toolschallenger.api.pagamento.api.mapper.PagamentoMapper;
import com.joao.toolschallenger.api.pagamento.domain.StatusTransacao;
import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import com.joao.toolschallenger.api.pagamento.exception.EstornoNaoPermitidoException;
import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;
import com.joao.toolschallenger.api.pagamento.exception.TransacaoNaoEncontradaException;
import com.joao.toolschallenger.api.pagamento.service.PagamentoService;
import com.joao.toolschallenger.api.pagamento.service.dto.NovoPagamento;
import com.joao.toolschallenger.api.pagamento.service.dto.ResultadoPagamento;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.data.core.TypeInformation;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PagamentoController.class)
@Import(PagamentoMapper.class)
@ActiveProfiles("test")
class PagamentoControllerTest {

    private static final String ID = "100023568900001";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PagamentoService service;

    private static String json(String dataHora, String tipo, String parcelas) {
        return """
                {"transacao":{"cartao":"4444********1234","id":"%s",
                  "descricao":{"valor":"500.50","dataHora":"%s","estabelecimento":"PetShop Mundo cão"},
                  "formaPagamento":{"tipo":"%s","parcelas":"%s"}}}
                """.formatted(ID, dataHora, tipo, parcelas);
    }

    private static String jsonDoDesafio() {
        return json("01/05/2021 18:30:00", "AVISTA", "1");
    }

    private static Transacao transacao(StatusTransacao status) {
        return new Transacao(ID, "4444********1234", new BigDecimal("500.50"), LocalDateTime.of(2021, 5, 1, 18, 30),
                "PetShop Mundo cão", "1234567890", "147258369", status, TipoPagamento.AVISTA, 1);
    }

    // ---- fluxos de sucesso ----

    @Test
    void deveResponder201ComLocationAoPagarComIdNovo() throws Exception {
        when(service.pagar(any(NovoPagamento.class)))
                .thenReturn(new ResultadoPagamento(transacao(StatusTransacao.AUTORIZADO), true));

        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(jsonDoDesafio()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/pagamentos/" + ID)))
                .andExpect(jsonPath("$.transacao.id").value(ID))
                .andExpect(jsonPath("$.transacao.descricao.valor").value("500.50"))
                .andExpect(jsonPath("$.transacao.descricao.dataHora").value("01/05/2021 18:30:00"))
                .andExpect(jsonPath("$.transacao.descricao.nsu").value("1234567890"))
                .andExpect(jsonPath("$.transacao.descricao.codigoAutorizacao").value("147258369"))
                .andExpect(jsonPath("$.transacao.descricao.status").value("AUTORIZADO"))
                .andExpect(jsonPath("$.transacao.formaPagamento.tipo").value("AVISTA"))
                .andExpect(jsonPath("$.transacao.formaPagamento.parcelas").value("1"));
    }

    @Test
    void deveResponder200SemLocationAoPagarComIdRepetido() throws Exception {
        when(service.pagar(any(NovoPagamento.class)))
                .thenReturn(new ResultadoPagamento(transacao(StatusTransacao.AUTORIZADO), false));

        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(jsonDoDesafio()))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.transacao.id").value(ID));
    }

    @Test
    void deveResponder200AoBuscarPorIdExistente() throws Exception {
        when(service.buscarPorId(ID)).thenReturn(transacao(StatusTransacao.AUTORIZADO));

        mockMvc.perform(get("/pagamentos/{id}", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacao.id").value(ID))
                .andExpect(jsonPath("$.transacao.descricao.status").value("AUTORIZADO"));
    }

    @Test
    void deveUsarPaginacaoPadraoAoListarSemParametros() throws Exception {
        when(service.listar(any(Pageable.class)))
                .thenAnswer(inv -> new PageImpl<>(List.of(transacao(StatusTransacao.AUTORIZADO)),
                        inv.getArgument(0), 1));

        mockMvc.perform(get("/pagamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].transacao.id").value(ID))
                .andExpect(jsonPath("$.page.size").value(20))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(service).listar(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
        assertThat(captor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "dataHora"));
    }

    @Test
    void deveResponder200ComStatusCanceladoAoEstornar() throws Exception {
        Transacao cancelada = transacao(StatusTransacao.AUTORIZADO);
        cancelada.estornar(LocalDateTime.of(2021, 5, 2, 10, 0));
        when(service.estornar(ID)).thenReturn(cancelada);

        mockMvc.perform(post("/pagamentos/{id}/estorno", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacao.descricao.status").value("CANCELADO"));
    }

    // ---- tratamento de erros (ApiExceptionHandler) ----

    @Test
    void deveResponder400ComUmaMensagemPorCampoAoPagarComCamposInvalidos() throws Exception {
        String corpo = """
                {"transacao":{"cartao":"4444333322221111","id":"",
                  "descricao":{"valor":"","dataHora":"2021-05-01","estabelecimento":"Loja"},
                  "formaPagamento":{"tipo":"PARCELADO_LOJA","parcelas":"0"}}}
                """;

        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.erros['transacao.descricao.valor']").value("valor é obrigatório"))
                .andExpect(jsonPath("$.erros['transacao.id']").value("id é obrigatório"))
                .andExpect(jsonPath("$.erros['transacao.cartao']").value(
                        "cartao deve estar mascarado no formato 4444********1234 (4 dígitos, 8 asteriscos, 4 dígitos)"))
                .andExpect(jsonPath("$.erros['transacao.descricao.dataHora']").exists())
                .andExpect(jsonPath("$.erros['transacao.formaPagamento.tipo']").exists())
                .andExpect(jsonPath("$.erros['transacao.formaPagamento.parcelas']").exists())
                .andExpect(jsonPath("$.erros", not(hasKey("transacao.descricao.estabelecimento"))));
    }

    @Test
    void deveResponder400AoPagarComJsonMalformado() throws Exception {
        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content("{\"transacao\": {"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Corpo da requisição ausente ou com JSON malformado"));
    }

    @Test
    void deveResponder400AoPagarComDataHoraInexistente() throws Exception {
        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON)
                        .content(json("31/02/2021 18:30:00", "AVISTA", "1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(
                        "dataHora inválida: '31/02/2021 18:30:00' não é uma data/hora existente (formato dd/MM/yyyy HH:mm:ss)"));
    }

    @Test
    void deveResponder400AoListarOrdenandoPorCampoInexistente() throws Exception {
        when(service.listar(any(Pageable.class)))
                .thenThrow(new PropertyReferenceException("foo", TypeInformation.of(Transacao.class), List.of()));

        mockMvc.perform(get("/pagamentos").param("sort", "foo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Não é possível ordenar pelo campo 'foo'"));
    }

    @Test
    void deveResponder404AoBuscarIdInexistente() throws Exception {
        when(service.buscarPorId("nao-existe")).thenThrow(new TransacaoNaoEncontradaException("nao-existe"));

        mockMvc.perform(get("/pagamentos/{id}", "nao-existe"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Transação não encontrada"))
                .andExpect(jsonPath("$.detail").value("Transação não encontrada: nao-existe"));
    }

    @Test
    void deveResponder422AoEstornarTransacaoJaCancelada() throws Exception {
        EstornoNaoPermitidoException excecao = new EstornoNaoPermitidoException(ID, StatusTransacao.CANCELADO);
        when(service.estornar(ID)).thenThrow(excecao);

        mockMvc.perform(post("/pagamentos/{id}/estorno", ID))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"))
                .andExpect(jsonPath("$.detail").value(excecao.getMessage()));
    }

    @Test
    void deveResponder422AoPagarComParcelasInvalidas() throws Exception {
        ParcelasInvalidasException excecao =
                new ParcelasInvalidasException(TipoPagamento.PARCELADO_LOJA, "2 ou mais parcelas", 1);
        when(service.pagar(any(NovoPagamento.class))).thenThrow(excecao);

        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON)
                        .content(json("01/05/2021 18:30:00", "PARCELADO LOJA", "1")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Pagamento PARCELADO LOJA deve ter 2 ou mais parcelas, mas recebeu 1"));
    }

    static Stream<Arguments> conflitos() {
        return Stream.of(
                Arguments.of(new ObjectOptimisticLockingFailureException(Transacao.class, 1L),
                        "A transação foi alterada por outra requisição; consulte o estado atual e tente novamente"),
                Arguments.of(new DataIntegrityViolationException(
                                "duplicate key value violates unique constraint \"uk_transacao_id_transacao\""),
                        "Já existe uma transação com este id ou os dados conflitam com o estado atual"));
    }

    @ParameterizedTest
    @MethodSource("conflitos")
    void deveResponder409SemVazarDetalhesAoEstornarComConflito(RuntimeException excecao, String detalheEsperado)
            throws Exception {
        when(service.estornar(ID)).thenThrow(excecao);

        String corpo = mockMvc.perform(post("/pagamentos/{id}/estorno", ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito"))
                .andExpect(jsonPath("$.detail").value(detalheEsperado))
                .andReturn().getResponse().getContentAsString();

        assertThat(corpo).doesNotContain("uk_transacao_id_transacao", "duplicate key", "Transacao");
    }
}
