package br.com.fincore.movimentacoes.presentation;

import br.com.fincore.cadastros.application.CategoriaService;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.*;
import br.com.fincore.movimentacoes.application.LancamentoService;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.infrastructure.LiquidacaoFinanceiraRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class LancamentoControllerTest {
    private static final String URL = "/api/v1/lancamentos";
    private static final String LIQUIDACAO = """
            {"valor":"91.25","dataLiquidacao":"2026-11-01"}
            """;

    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper json;
    @Autowired private ContaFinanceiraService contas;
    @Autowired private CategoriaService categorias;
    @Autowired private LancamentoService lancamentos;
    @Autowired private LiquidacaoFinanceiraRepository liquidacoes;
    @Autowired private TransactionTemplate transacoes;

    private MockMvc mvc;
    private Long conta;
    private Long categoria;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        conta = conta(ContextoFinanceiro.PF);
        categoria = categoria(TipoCategoria.DESPESA);
    }

    @Test
    void criaAtualizaEFiltraComPrecisaoDecimal() throws Exception {
        long id = criar();
        mvc.perform(put(URL + "/" + id).contentType(APPLICATION_JSON)
                        .content(dados("DESPESA", "PF", categoria, conta, "\"12345678901234567.89\"")
                                .replace("Registro sintético", "Registro revisado")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valorPrevisto").value("12345678901234567.89"));

        mvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.descricao").value("Registro revisado"))
                .andExpect(jsonPath("$.contaId").value(conta));

        mvc.perform(get(URL).param("tipo", "DESPESA").param("contexto", "PF")
                        .param("categoriaId", categoria.toString()).param("contaId", conta.toString())
                        .param("status", "PENDENTE").param("inicio", "2026-10-01").param("fim", "2026-10-20")
                        .param("descricao", "REVISADO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros.length()").value(1))
                .andExpect(jsonPath("$.registros[0].id").value(id))
                .andExpect(jsonPath("$.previsto").value("12345678901234567.89"))
                .andExpect(jsonPath("$.pendente").value("12345678901234567.89"))
                .andExpect(jsonPath("$.liquidado").value("0.00"));

        mvc.perform(get(URL).param("contaId", conta.toString()).param("inicio", "2026-10-21"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros").isEmpty());
        mvc.perform(get(URL).param("contaId", conta.toString()).param("contexto", "PJ"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros").isEmpty());
        mvc.perform(get(URL + "/99999999")).andExpect(status().isNotFound());
    }

    @Test
    void cadastraReceitaPjComCategoriaCompartilhada() throws Exception {
        mvc.perform(post(URL).contentType(APPLICATION_JSON)
                        .content(dados("RECEITA", "PJ", categoria(TipoCategoria.RECEITA),
                                conta(ContextoFinanceiro.PJ), "\"150.00\"")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("RECEITA"))
                .andExpect(jsonPath("$.contexto").value("PJ"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"100.00", "\"0.00\"", "\"-1\"", "\"1.001\"", "\"123456789012345678.00\"", "\"1e2\""})
    void rejeitaValoresInvalidos(String valor) throws Exception {
        mvc.perform(post(URL).contentType(APPLICATION_JSON).content(dados("DESPESA", "PF", categoria, conta, valor)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
    }

    @Test
    void rejeitaIncompatibilidadeEInatividade() throws Exception {
        rejeitarCriacao("RECEITA", "PF", categoria, conta);
        rejeitarCriacao("DESPESA", "PJ", categoria, conta);
        contas.inativar(conta);
        rejeitarCriacao("DESPESA", "PF", categoria, conta);
        contas.ativar(conta);
        categorias.inativar(categoria);
        rejeitarCriacao("DESPESA", "PF", categoria, conta);
    }

    @Test
    void registraQuitacaoIntegralComValorDiferenteEProtegeHistorico() throws Exception {
        var id = criar();
        mvc.perform(post(URL + "/" + id + "/liquidar").contentType(APPLICATION_JSON).content(LIQUIDACAO))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("LIQUIDADO"))
                .andExpect(jsonPath("$.valorPrevisto").value("100.00"))
                .andExpect(jsonPath("$.valorLiquidado").value("91.25"))
                .andExpect(jsonPath("$.dataLiquidacao").value("2026-11-01"));

        mvc.perform(post(URL + "/" + id + "/liquidar").contentType(APPLICATION_JSON).content(LIQUIDACAO))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("LANCAMENTO_NAO_PENDENTE"));
        mvc.perform(patch(URL + "/" + id + "/cancelar")).andExpect(status().isConflict());
        mvc.perform(put(URL + "/" + id).contentType(APPLICATION_JSON)
                        .content(dados("DESPESA", "PF", categoria, conta, "\"200.00\"")))
                .andExpect(status().isConflict());
        assertThat(liquidacoes.existsByLancamentoId(id)).isTrue();
    }

    @Test
    void cancelaSemExcluirERejeitaLiquidacaoPosterior() throws Exception {
        var id = criar();
        mvc.perform(patch(URL + "/" + id + "/cancelar")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(get(URL + "/" + id)).andExpect(status().isOk());
        mvc.perform(post(URL + "/" + id + "/liquidar").contentType(APPLICATION_JSON).content(LIQUIDACAO))
                .andExpect(status().isConflict());
        mvc.perform(get(URL).param("contaId", conta.toString()).param("status", "CANCELADO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros.length()").value(1))
                .andExpect(jsonPath("$.previsto").value("0.00"));
        assertThat(liquidacoes.existsByLancamentoId(id)).isFalse();
    }

    @Test
    void rejeitaLiquidacaoComContaInativaSemAlterarEstado() throws Exception {
        var id = criar();
        contas.inativar(conta);
        mvc.perform(post(URL + "/" + id + "/liquidar").contentType(APPLICATION_JSON).content(LIQUIDACAO))
                .andExpect(status().isBadRequest());
        verificarPendente(id);
    }

    @Test
    void rollbackReverteStatusELiquidacaoJuntos() throws Exception {
        var id = criar();
        transacoes.executeWithoutResult(transacao -> {
            lancamentos.liquidar(id, new BigDecimal("91.25"), LocalDate.of(2026, 11, 1));
            transacao.setRollbackOnly();
        });
        verificarPendente(id);
    }

    @Test
    void duasRequisicoesConcorrentesGeramUmaUnicaLiquidacao() throws Exception {
        var id = criar();
        var prontas = new CountDownLatch(2);
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Integer> tentativa = () -> {
                prontas.countDown();
                if (!iniciar.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Espera excedida.");
                return mvc.perform(post(URL + "/" + id + "/liquidar").contentType(APPLICATION_JSON)
                        .content(LIQUIDACAO)).andReturn().getResponse().getStatus();
            };
            var primeira = executor.submit(tentativa);
            var segunda = executor.submit(tentativa);
            assertThat(prontas.await(5, TimeUnit.SECONDS)).isTrue();
            iniciar.countDown();
            assertThat(new Integer[]{primeira.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(200, 409);
        }
        var registro = lancamentos.buscar(id);
        assertThat(registro.status()).isEqualTo(StatusLancamento.LIQUIDADO);
        assertThat(registro.valorLiquidado()).isEqualByComparingTo("91.25");
        assertThat(liquidacoes.existsByLancamentoId(id)).isTrue();
    }

    private void verificarPendente(long id) {
        assertThat(lancamentos.buscar(id).status()).isEqualTo(StatusLancamento.PENDENTE);
        assertThat(liquidacoes.existsByLancamentoId(id)).isFalse();
    }

    private void rejeitarCriacao(String tipo, String contexto, Long categoria, Long conta) throws Exception {
        mvc.perform(post(URL).contentType(APPLICATION_JSON)
                        .content(dados(tipo, contexto, categoria, conta, "\"100.00\"")))
                .andExpect(status().isBadRequest());
    }

    private Long conta(ContextoFinanceiro contexto) {
        return contas.cadastrar("Conta sintética " + UUID.randomUUID(), contexto, TipoConta.CARTEIRA,
                new BigDecimal("500.00"), LocalDate.of(2026, 9, 1)).getId();
    }

    private Long categoria(TipoCategoria tipo) {
        return categorias.cadastrar("Categoria sintética " + UUID.randomUUID(), tipo).getId();
    }

    private long criar() throws Exception {
        var resposta = mvc.perform(post(URL).contentType(APPLICATION_JSON)
                        .content(dados("DESPESA", "PF", categoria, conta, "\"100.00\"")))
                .andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDENTE")).andReturn().getResponse();
        return json.readTree(resposta.getContentAsString()).get("id").longValue();
    }

    private String dados(String tipo, String contexto, Long categoria, Long conta, String valorJson) {
        return """
                {"tipo":"%s","contexto":"%s","categoriaId":%d,"contaId":%d,
                 "descricao":"Registro sintético","valorPrevisto":%s,
                 "dataCompetencia":"2026-10-01","dataVencimento":"2026-10-20"}
                """.formatted(tipo, contexto, categoria, conta, valorJson);
    }
}
