package br.com.fincore.movimentacoes.presentation;

import br.com.fincore.cadastros.application.CategoriaService;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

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
class ContasAPagarControllerTest {
    private static final String API = "/api/v1";
    private static final String PAGAMENTO = """
            {"valor":"89.50","dataLiquidacao":"2026-12-31"}
            """;

    @Autowired private WebApplicationContext contexto;
    @Autowired private ObjectMapper json;
    @Autowired private ContaFinanceiraService contas;
    @Autowired private CategoriaService categorias;

    private MockMvc mvc;
    private Long conta;
    private Long categoria;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
        conta = conta(ContextoFinanceiro.PJ);
        categoria = categoria(TipoCategoria.DESPESA);
    }

    @Test
    void registraUmaFaturaPorCartaoEMesEReutilizaALiquidacaoDaDespesa() throws Exception {
        long cartao = criarCartao();
        long lancamento = idDespesa(fatura(cartao, conta, categoria, "2026-12").andExpect(status().isCreated())
                .andExpect(jsonPath("$.referencia").value("2026-12"))
                .andExpect(jsonPath("$.lancamento.dataCompetencia").value("2026-12-01")));
        fatura(cartao, conta, categoria, "2026-12").andExpect(status().isConflict());
        var url = API + "/lancamentos/" + lancamento;
        mvc.perform(delete(url)).andExpect(status().isMethodNotAllowed());
        mvc.perform(patch(url + "/cancelar")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("LANCAMENTO_GERENCIADO"));

        pagar(lancamento).andExpect(status().isOk()).andExpect(jsonPath("$.valorLiquidado").value("89.50"));
        pagar(lancamento).andExpect(status().isConflict());
        mvc.perform(get(API + "/contas-a-pagar").param("contexto", "PJ").param("status", "LIQUIDADO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[?(@.cartaoId == " + cartao + ")].lancamento.status")
                        .value(org.hamcrest.Matchers.contains("LIQUIDADO")));
        mvc.perform(get(API + "/lancamentos").param("tipo", "DESPESA").param("contaId", conta.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros.length()").value(1))
                .andExpect(jsonPath("$.liquidado").value("89.50"));
    }

    @Test
    void validaContaCategoriaEStatusDoCartaoPreservandoFaturaExistente() throws Exception {
        long cartao = criarCartao();
        fatura(cartao, conta(ContextoFinanceiro.PF), categoria, "2026-12").andExpect(status().isBadRequest());
        fatura(cartao, conta, categoria(TipoCategoria.RECEITA), "2026-12").andExpect(status().isBadRequest());
        long lancamento = idDespesa(fatura(cartao, conta, categoria, "2026-12").andExpect(status().isCreated()));
        statusCartao(cartao, false).andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(false));
        fatura(cartao, conta, categoria, "2027-01").andExpect(status().isBadRequest());
        pagar(lancamento).andExpect(status().isOk());
        statusCartao(cartao, true).andExpect(status().isOk()).andExpect(jsonPath("$.ativo").value(true));
        fatura(cartao, conta, categoria, "2027-01").andExpect(status().isCreated());
    }

    @Test
    void criacaoConcorrenteDaMesmaFaturaTemUmaUnicaDespesa() throws Exception {
        long cartao = criarCartao();
        var prontas = new CountDownLatch(2);
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> tentativa = () -> {
                prontas.countDown();
                if (!iniciar.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Espera excedida.");
                return fatura(cartao, conta, categoria, "2026-12").andReturn().getResponse().getStatus();
            };
            var primeira = executor.submit(tentativa);
            var segunda = executor.submit(tentativa);
            assertThat(prontas.await(5, TimeUnit.SECONDS)).isTrue();
            iniciar.countDown();
            assertThat(new Integer[]{primeira.get(15, TimeUnit.SECONDS), segunda.get(15, TimeUnit.SECONDS)})
                    .containsExactlyInAnyOrder(201, 409);
        }
        mvc.perform(get(API + "/lancamentos").param("contaId", conta.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros.length()").value(1));
    }

    @Test
    void geraParcelasUmaVezEProjetaSomentePendentesPorContexto() throws Exception {
        var chave = UUID.randomUUID();
        var corpo = financiamento(3, "\"2027-02-28\",\"2027-03-31\"", "\"101.25\"");
        var criado = criarFinanciamento(chave, corpo).andExpect(status().isCreated())
                .andExpect(jsonPath("$.parcelasRestantes").value(3))
                .andExpect(jsonPath("$.proximoVencimento").value("2027-01-31"))
                .andExpect(jsonPath("$.parcelas[1].lancamento.dataVencimento").value("2027-02-28"))
                .andReturn().getResponse();
        var id = json.readTree(criado.getContentAsString()).get("id").longValue();
        criarFinanciamento(chave, corpo).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        criarFinanciamento(chave, corpo.replace("101.25", "102.25")).andExpect(status().isConflict());
        var primeiraParcela = json.readTree(criado.getContentAsString())
                .get("parcelas").get(0).get("lancamento").get("id").longValue();
        pagar(primeiraParcela).andExpect(status().isOk());
        mvc.perform(get(criado.getHeader("Location"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.parcelasRestantes").value(2))
                .andExpect(jsonPath("$.proximoVencimento").value("2027-02-28"));
        mvc.perform(get(API + "/financiamentos/projecao").param("inicio", "2027-01-01").param("contexto", "PJ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.mes == '2027-02' && @.contexto == 'PJ')].valor")
                        .value(org.hamcrest.Matchers.hasItem("101.25")));
        mvc.perform(get(API + "/lancamentos").param("contaId", conta.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros.length()").value(3));
    }

    @Test
    void invalidaCronogramaEReverteContratoSeDespesaForInvalida() throws Exception {
        var chave = UUID.randomUUID();
        criarFinanciamento(chave, financiamento(2, "", "\"10.00\"")).andExpect(status().isBadRequest());
        criarFinanciamento(chave, financiamento(2, "\"2027-01-31\"", "\"10.00\""))
                .andExpect(status().isBadRequest());
        criarFinanciamento(chave, financiamento(1, "", "10.00")).andExpect(status().isBadRequest());
        categorias.inativar(categoria);
        criarFinanciamento(chave, financiamento(1, "", "\"10.00\"")).andExpect(status().isBadRequest());
        mvc.perform(get(API + "/lancamentos").param("contaId", conta.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.registros").isEmpty());
        categorias.ativar(categoria);
        criarFinanciamento(chave, financiamento(1, "", "\"10.00\"")).andExpect(status().isCreated());
    }

    private Long conta(ContextoFinanceiro contexto) {
        return contas.cadastrar("Conta sintética " + UUID.randomUUID(), contexto, TipoConta.CARTEIRA,
                BigDecimal.ZERO, LocalDate.of(2026, 12, 1)).getId();
    }

    private Long categoria(TipoCategoria tipo) {
        return categorias.cadastrar("Categoria sintética " + UUID.randomUUID(), tipo).getId();
    }

    private long criarCartao() throws Exception {
        var resposta = mvc.perform(post(API + "/cartoes").contentType(APPLICATION_JSON).content("""
                {"identificacao":"Cartão sintético","contexto":"PJ"}
                """)).andExpect(status().isCreated()).andReturn().getResponse();
        return json.readTree(resposta.getContentAsString()).get("id").longValue();
    }

    private long idDespesa(ResultActions resposta) throws Exception {
        return json.readTree(resposta.andReturn().getResponse().getContentAsString()).get("lancamento").get("id").longValue();
    }

    private ResultActions fatura(long cartao, Long conta, Long categoria, String referencia) throws Exception {
        return mvc.perform(post(API + "/cartoes/" + cartao + "/faturas").contentType(APPLICATION_JSON).content("""
                {"referencia":"%s","vencimento":"2027-01-10","categoriaId":%d,"contaId":%d,"valor":"100.00"}
                """.formatted(referencia, categoria, conta)));
    }

    private ResultActions statusCartao(long cartao, boolean ativo) throws Exception {
        return mvc.perform(patch(API + "/cartoes/" + cartao + "/status").contentType(APPLICATION_JSON)
                .content("{\"ativo\":" + ativo + "}"));
    }

    private ResultActions pagar(long lancamento) throws Exception {
        return mvc.perform(post(API + "/lancamentos/" + lancamento + "/liquidar")
                .contentType(APPLICATION_JSON).content(PAGAMENTO));
    }

    private ResultActions criarFinanciamento(UUID chave, String corpo) throws Exception {
        return mvc.perform(post(API + "/financiamentos").header("Idempotency-Key", chave)
                .contentType(APPLICATION_JSON).content(corpo));
    }

    private String financiamento(int quantidade, String datas, String valor) {
        return """
                {"descricao":"Financiamento sintético","contexto":"PJ","categoriaId":%d,"contaId":%d,
                 "valorParcela":%s,"quantidadeParcelas":%d,"proximoVencimento":"2027-01-31","demaisVencimentos":[%s]}
                """.formatted(categoria, conta, valor, quantidade, datas);
    }
}
