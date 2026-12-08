package br.com.fincore.movimentacoes.presentation;

import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.cadastros.domain.TipoConta;
import br.com.fincore.movimentacoes.infrastructure.TransferenciaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class TransferenciaControllerTest {
    private static final String URL = "/api/v1/transferencias";

    @Autowired private WebApplicationContext contexto;
    @Autowired private ContaFinanceiraService contas;
    @Autowired private TransferenciaRepository transferencias;

    private MockMvc mvc;
    private Long origem;
    private Long destino;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        origem = criarConta(ContextoFinanceiro.PF);
        destino = criarConta(ContextoFinanceiro.PJ);
    }

    @Test
    void registraTransferenciaEntreContextosComValorExatoEConsultaPorIdEPeriodo() throws Exception {
        var resposta = mvc.perform(envio(UUID.randomUUID(), destino, "\"12345678901234567.89\""))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.origem.contexto").value("PF"))
                .andExpect(jsonPath("$.destino.contexto").value("PJ"))
                .andExpect(jsonPath("$.valor").value("12345678901234567.89"))
                .andReturn().getResponse();

        mvc.perform(get(resposta.getHeader("Location"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.destino.id").value(destino));

        contas.inativar(destino);
        mvc.perform(get(URL).param("origemId", origem.toString()).param("destinoId", destino.toString())
                        .param("inicio", "2026-12-01").param("fim", "2026-12-01"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(URL).param("origemId", origem.toString()).param("inicio", "2026-12-02"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(URL + "/99999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/lancamentos").param("contaId", origem.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros").isEmpty())
                .andExpect(jsonPath("$.liquidado").value("0.00"));
    }

    @Test
    void rejeitaContasInvalidasEValoresInvalidosSemPersistirTransferencia() throws Exception {
        mvc.perform(envio(UUID.randomUUID(), origem, "\"5.00\"")).andExpect(status().isBadRequest());
        mvc.perform(envio(UUID.randomUUID(), destino, "5.00")).andExpect(status().isBadRequest());
        mvc.perform(envio(UUID.randomUUID(), destino, "\"0.00\"")).andExpect(status().isBadRequest());
        contas.inativar(destino);
        mvc.perform(envio(UUID.randomUUID(), destino, "\"5.00\"")).andExpect(status().isBadRequest());
        mvc.perform(envio(UUID.randomUUID(), 99999999L, "\"5.00\"")).andExpect(status().isNotFound());
        mvc.perform(get(URL).param("inicio", "2026-12-02").param("fim", "2026-12-01"))
                .andExpect(status().isBadRequest());
        assertThat(transferencias.findByContaOrigemId(origem)).isEmpty();
    }

    @Test
    void repeticaoRetornaRegistroEChaveReutilizadaComDadosDiferentesConflita() throws Exception {
        var chave = UUID.randomUUID();
        mvc.perform(envio(chave, destino, "\"50.00\"")).andExpect(status().isCreated());
        mvc.perform(envio(chave, destino, "\"50\"")).andExpect(status().isOk());
        mvc.perform(envio(chave, destino, "\"51.00\"")).andExpect(status().isConflict());
        mvc.perform(envio(UUID.randomUUID(), destino, "\"50.00\"")).andExpect(status().isCreated());
        assertThat(transferencias.findByContaOrigemId(origem)).hasSize(2);
    }

    @Test
    void requisicoesConcorrentesComMesmaChavePersistemUmaTransferencia() throws Exception {
        var chave = UUID.randomUUID();
        var prontas = new CountDownLatch(2);
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> tentativa = () -> {
                prontas.countDown();
                if (!iniciar.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Espera excedida.");
                return mvc.perform(envio(chave, destino, "\"50.00\"")).andReturn().getResponse().getStatus();
            };
            var primeira = executor.submit(tentativa);
            var segunda = executor.submit(tentativa);
            assertThat(prontas.await(5, TimeUnit.SECONDS)).isTrue();
            iniciar.countDown();
            assertThat(new Integer[]{primeira.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(201, 200);
        }
        assertThat(transferencias.findByContaOrigemId(origem)).hasSize(1);
    }

    private Long criarConta(ContextoFinanceiro contexto) {
        return contas.cadastrar("Conta sintética " + UUID.randomUUID(), contexto, TipoConta.CARTEIRA, BigDecimal.ZERO,
                LocalDate.of(2026, 12, 1)).getId();
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder envio(UUID chave, Long destino,
                                                                                          String valorJson) {
        return post(URL).header("Idempotency-Key", chave).contentType(APPLICATION_JSON).content("""
                {"origemId":%d,"destinoId":%d,"valor":%s,"dataTransferencia":"2026-12-01"}
                """.formatted(origem, destino, valorJson));
    }
}
