package com.joao.toolschallenger.api.pagamento.api;

import com.jayway.jsonpath.JsonPath;
import com.joao.toolschallenger.api.TestcontainersConfiguration;
import com.joao.toolschallenger.api.pagamento.repository.TransacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Ponta a ponta: HTTP → controller → mapper → service → strategy → repository → Postgres (Testcontainers). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class PagamentoIntegrationTest {

    private static final String ID = "100023568900001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TransacaoRepository repository;

    @BeforeEach
    void limparBanco() {
        repository.deleteAll();
    }

    private static String json(String id, String dataHora, String tipo, String parcelas) {
        return """
                {"transacao":{"cartao":"4444********1234","id":"%s",
                  "descricao":{"valor":"500.50","dataHora":"%s","estabelecimento":"PetShop Mundo cão"},
                  "formaPagamento":{"tipo":"%s","parcelas":"%s"}}}
                """.formatted(id, dataHora, tipo, parcelas);
    }

    private MvcResult pagar(String corpo) throws Exception {
        return mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(corpo)).andReturn();
    }

    @Test
    void deveCompletarCicloDeVidaAoPagarConsultarEEstornar() throws Exception {
        String desafio = json(ID, "01/05/2021 18:30:00", "AVISTA", "1");

        // 1. pagamento novo
        MvcResult criado = pagar(desafio);
        assertThat(criado.getResponse().getStatus()).isEqualTo(201);
        String location = criado.getResponse().getHeader("Location");
        assertThat(location).endsWith("/pagamentos/" + ID);
        String nsu = JsonPath.read(criado.getResponse().getContentAsString(), "$.transacao.descricao.nsu");

        // 2. seguir o Location
        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacao.id").value(ID))
                .andExpect(jsonPath("$.transacao.cartao").value("4444********1234"))
                .andExpect(jsonPath("$.transacao.descricao.valor").value("500.50"))
                .andExpect(jsonPath("$.transacao.descricao.dataHora").value("01/05/2021 18:30:00"))
                .andExpect(jsonPath("$.transacao.descricao.estabelecimento").value("PetShop Mundo cão"))
                .andExpect(jsonPath("$.transacao.descricao.nsu", matchesPattern("\\d{10}")))
                .andExpect(jsonPath("$.transacao.descricao.codigoAutorizacao", matchesPattern("\\d{9}")))
                .andExpect(jsonPath("$.transacao.descricao.status").value("AUTORIZADO"))
                .andExpect(jsonPath("$.transacao.formaPagamento.tipo").value("AVISTA"))
                .andExpect(jsonPath("$.transacao.formaPagamento.parcelas").value("1"));

        // 3. reenvio idempotente: 200 com o mesmo NSU, sem nova linha no banco
        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON).content(desafio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacao.descricao.nsu").value(nsu));
        assertThat(repository.count()).isEqualTo(1);

        // 4. listagem
        mockMvc.perform(get("/pagamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].transacao.id").value(ID))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        // 5. estorno, persistido
        mockMvc.perform(post("/pagamentos/{id}/estorno", ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transacao.descricao.status").value("CANCELADO"));
        mockMvc.perform(get(location))
                .andExpect(jsonPath("$.transacao.descricao.status").value("CANCELADO"));
        assertThat(repository.findByIdTransacao(ID).orElseThrow().getDataEstorno()).isNotNull();

        // 6. segundo estorno
        mockMvc.perform(post("/pagamentos/{id}/estorno", ID))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "Estorno não permitido para a transação " + ID + ": a transação já foi cancelada"));
    }

    @Test
    void deveResponder422SemGravarAoPagarParceladoComUmaParcela() throws Exception {
        mockMvc.perform(post("/pagamentos").contentType(MediaType.APPLICATION_JSON)
                        .content(json(ID, "01/05/2021 18:30:00", "PARCELADO LOJA", "1")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Pagamento PARCELADO LOJA deve ter 2 ou mais parcelas, mas recebeu 1"));

        assertThat(repository.count()).isZero();
        mockMvc.perform(get("/pagamentos/{id}", ID)).andExpect(status().isNotFound());
    }

    @Test
    void deveOrdenarPorDataHoraDecrescenteEPaginarAoListar() throws Exception {
        pagar(json("T1", "01/05/2021 10:00:00", "AVISTA", "1"));
        pagar(json("T3", "03/05/2021 10:00:00", "PARCELADO EMISSOR", "3"));
        pagar(json("T2", "02/05/2021 10:00:00", "PARCELADO LOJA", "2"));

        mockMvc.perform(get("/pagamentos").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].transacao.id").value("T3"))
                .andExpect(jsonPath("$.content[1].transacao.id").value("T2"))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));

        mockMvc.perform(get("/pagamentos").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].transacao.id").value("T1"));
    }

    @Test
    void deveAceitarApenasUmEstornoAoEstornarConcorrentemente() throws Exception {
        pagar(json(ID, "01/05/2021 18:30:00", "AVISTA", "1"));

        int requisicoes = 2;
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(requisicoes);
        try {
            Callable<Integer> estornar = () -> {
                largada.await();
                return mockMvc.perform(post("/pagamentos/{id}/estorno", ID)).andReturn().getResponse().getStatus();
            };
            List<Future<Integer>> futuros = new ArrayList<>();
            for (int i = 0; i < requisicoes; i++) {
                futuros.add(executor.submit(estornar));
            }
            largada.countDown();

            List<Integer> status = new ArrayList<>();
            for (Future<Integer> futuro : futuros) {
                status.add(futuro.get());
            }

            // Um vence; o outro perde no lock otimista (409) ou já encontra a transação cancelada (422).
            assertThat(status).containsOnlyOnce(200);
            assertThat(status).filteredOn(s -> s != 200).singleElement().isIn(409, 422);
        } finally {
            executor.shutdownNow();
        }

        assertThat(repository.findByIdTransacao(ID).orElseThrow().getVersion()).isEqualTo(1L);
    }
}
