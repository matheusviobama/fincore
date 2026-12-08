package br.com.fincore.relatorios;

import br.com.fincore.cadastros.application.CategoriaService;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.*;
import br.com.fincore.movimentacoes.application.*;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class RelatorioControllerTest {
    private static final String URL = "/api/v1/relatorios";
    private static final LocalDate ABERTURA = LocalDate.of(2042, 1, 1);
    private static final LocalDate FEVEREIRO = LocalDate.of(2042, 2, 1);
    private static final LocalDate MARCO = LocalDate.of(2042, 3, 1);

    @Autowired private WebApplicationContext context;
    @Autowired private ContaFinanceiraService contas;
    @Autowired private CategoriaService categorias;
    @Autowired private LancamentoService lancamentos;
    @Autowired private TransferenciaService transferencias;
    @Autowired private ContasAPagarService contasAPagar;

    @Test
    void separaPrevistoRealizadoFluxoSaldoEProjecaoSemDuplicidade() throws Exception {
        Long pj = conta(ContextoFinanceiro.PJ, "1000.00");
        Long pf = conta(ContextoFinanceiro.PF, "100.00");
        var receita = categorias.cadastrar("Receita sintética " + UUID.randomUUID(), TipoCategoria.RECEITA).getId();
        var despesa = categorias.cadastrar("Despesa sintética " + UUID.randomUUID(), TipoCategoria.DESPESA).getId();

        var primeira = registrar(TipoLancamento.RECEITA, pj, receita, "500.00", FEVEREIRO);
        lancamentos.liquidar(primeira, new BigDecimal("480.00"), ABERTURA);
        var segunda = registrar(TipoLancamento.RECEITA, pj, receita, "700.00", ABERTURA);
        lancamentos.liquidar(segunda, new BigDecimal("710.00"), FEVEREIRO.plusDays(11));
        var saida = registrar(TipoLancamento.DESPESA, pj, despesa, "250.00", FEVEREIRO);
        lancamentos.liquidar(saida, new BigDecimal("240.00"), FEVEREIRO.plusDays(13));
        transferencias.cadastrar(UUID.randomUUID(), new TransferenciaService.Dados(pj, pf, "Interna sintética",
                new BigDecimal("80.00"), FEVEREIRO.plusDays(9)));

        registrar(TipoLancamento.DESPESA, pj, despesa, "40.00", MARCO);
        var c = contasAPagar.criarCartao("Cartão sintético", ContextoFinanceiro.PJ);
        contasAPagar.criarFatura(c.id(), YearMonth.from(FEVEREIRO), MARCO.plusDays(4), despesa, pj, new BigDecimal("200.00"));
        contasAPagar.criarFinanciamento(UUID.randomUUID(), new ContasAPagarService.DadosFinanciamento(
                "Contrato sintético", ContextoFinanceiro.PJ, new BigDecimal("100.00"), despesa, pj, 2,
                MARCO.plusDays(5), List.of(MARCO.plusMonths(1).plusDays(5))));

        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get(URL).param("mes", "2042-02").param("contexto", "PJ").param("referencia", "2042-03-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensal.receitasPrevistas").value("500.00"))
                .andExpect(jsonPath("$.mensal.receitasRecebidas").value("710.00"))
                .andExpect(jsonPath("$.mensal.despesasPrevistas").value("250.00"))
                .andExpect(jsonPath("$.mensal.despesasPagas").value("240.00"))
                .andExpect(jsonPath("$.mensal.resultado").value("470.00"))
                .andExpect(jsonPath("$.fluxoCaixa").value("390.00"))
                .andExpect(jsonPath("$.saldos[?(@.id == " + pj + ")].incluindoDiaInicial").value(contains("1870.00")))
                .andExpect(jsonPath("$.saldos[?(@.id == " + pj + ")].aposDiaInicial").value(contains("1390.00")))
                .andExpect(jsonPath("$.evolucao.length()").value(12))
                .andExpect(jsonPath("$.evolucao[0].receitasRecebidas").value("480.00"))
                .andExpect(jsonPath("$.pendencias.registros[?(@.lancamento.categoriaId == " + despesa + ")].situacao")
                        .value(hasItems("VENCIDA", "PROXIMA", "FUTURA")))
                .andExpect(jsonPath("$.projecoes.length()").value(12))
                .andExpect(jsonPath("$.projecoes[0].aPagar").value("340.00"))
                .andExpect(jsonPath("$.projecoes[0].faturas").value("200.00"))
                .andExpect(jsonPath("$.projecoes[0].parcelas").value("100.00"))
                .andExpect(jsonPath("$.categorias[0].pago").value("240.00"));

        mvc.perform(get(URL).param("mes", "2042-02"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.transferenciasLiquidas").value("0.00"))
                .andExpect(jsonPath("$.fluxoCaixa").value("470.00"));
        mvc.perform(get(URL).param("mes", "2042-02").param("contexto", "PF"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mensal.resultado").value("0.00"))
                .andExpect(jsonPath("$.fluxoCaixa").value("80.00"))
                .andExpect(jsonPath("$.empresa").doesNotExist());
    }

    @Test
    void exportaDecimaisSemPerdaEProtegeCamposLivresNoCsv() throws Exception {
        var pj = conta(ContextoFinanceiro.PJ, "0.00");
        var categoria = categorias.cadastrar("CSV sintético " + UUID.randomUUID(), TipoCategoria.DESPESA).getId();
        lancamentos.criar(TipoLancamento.DESPESA, new LancamentoService.Dados("=1+1", ContextoFinanceiro.PJ,
                categoria, pj, new BigDecimal("12345678901234567.89"), LocalDate.of(2043, 1, 1), null));
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        mvc.perform(get(URL + "/csv").param("mes", "2043-01").param("contexto", "PJ"))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(header().string("Content-Disposition", containsString("fincore-2043-01.csv")))
                .andExpect(content().string(containsString("\"'=1+1\",DESPESA,12345678901234567.89,SEM_VENCIMENTO")));
        mvc.perform(get(URL).param("mes", "2043-01").param("diasProximos", "0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
    }

    private Long conta(ContextoFinanceiro contexto, String valor) {
        return contas.cadastrar("Conta sintética " + UUID.randomUUID(), contexto, TipoConta.CARTEIRA,
                new BigDecimal(valor), ABERTURA).getId();
    }

    private Long registrar(TipoLancamento tipo, Long conta, Long categoria, String valor, LocalDate vencimento) {
        return lancamentos.criar(tipo, new LancamentoService.Dados("Movimento sintético", ContextoFinanceiro.PJ,
                categoria, conta, new BigDecimal(valor), vencimento, vencimento)).id();
    }
}
