package br.com.fincore.empresa;

import br.com.fincore.cadastros.application.CategoriaService;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.*;
import br.com.fincore.empresa.domain.ParametrosTributarios;
import br.com.fincore.empresa.domain.TipoObrigacaoPj;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class EmpresaTest {
    private static final String API = "/api/v1/empresa";
    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper json;
    @Autowired private ContaFinanceiraService contas;
    @Autowired private CategoriaService categorias;

    @Test
    void aplicaFaixaDoSimplesEApenasATaxaESaldoDoTetoConfiguradosParaInss() {
        var mes = LocalDate.of(2026, 12, 1);
        var simples = new ParametrosTributarios(null, TipoObrigacaoPj.SIMPLES, "Faixa sintética", mes, mes,
                new BigDecimal("8.00"), new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("50000.00"));
        assertThat(simples.estimar(mes, new BigDecimal("7000"), new BigDecimal("20000")))
                .isEqualByComparingTo("385.00");
        assertThatIllegalArgumentException().isThrownBy(() -> simples.estimar(mes, BigDecimal.ONE, BigDecimal.ZERO));
        assertThatIllegalArgumentException().isThrownBy(() -> simples.estimar(mes.plusMonths(1), BigDecimal.ONE, BigDecimal.TEN));
        var inss = new ParametrosTributarios(null, TipoObrigacaoPj.INSS, "Parâmetro sintético", mes, mes,
                new BigDecimal("9.5"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("8000.00"));
        assertThat(inss.estimar(mes, new BigDecimal("3000"), new BigDecimal("6500"))).isEqualByComparingTo("142.50");
    }

    @Test
    void registraApuracaoZeroSemParametrosNemDespesa() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        var resposta = mvc.perform(post(API + "/tributos").contentType(APPLICATION_JSON)
                .content("{\"mes\":\"2026-10\",\"tipo\":\"SIMPLES\",\"referencia\":\"Apuração sintética\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.estimado").doesNotExist())
                .andReturn().getResponse();
        long id = json.readTree(resposta.getContentAsString()).get("id").longValue();
        mvc.perform(post(API + "/obrigacoes/" + id + "/apurar").contentType(APPLICATION_JSON)
                .content("{\"valor\":\"0.00\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.apurado").value("0.00"))
                .andExpect(jsonPath("$.despesa").doesNotExist());
    }

    @Test
    void estimaApuraEPagaSemDuplicarDespesa() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        var parametro = mvc.perform(post(API + "/parametros").contentType(APPLICATION_JSON).content("""
                {"tipo":"SIMPLES","identificacao":"Anexo sintético","inicio":"2026-12","fim":"2026-12",
                 "percentual":"8","deducao":"500.00","faixaInicial":"0.00","faixaFinal":"50000.00"}
                """)).andExpect(status().isCreated()).andReturn().getResponse();
        long parametroId = json.readTree(parametro.getContentAsString()).get("id").longValue();
        var estimativa = mvc.perform(post(API + "/estimativas").contentType(APPLICATION_JSON).content("""
                {"mes":"2026-12","parametroId":%d,"referencia":"Serviço sintético","base":"7000.00",
                 "referenciaCalculo":"20000.00"}
                """.formatted(parametroId))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.estimado").value("385.00")).andExpect(jsonPath("$.despesa").doesNotExist())
                .andReturn().getResponse();
        long id = json.readTree(estimativa.getContentAsString()).get("id").longValue();
        var conta = contas.cadastrar("Conta PJ " + UUID.randomUUID(), ContextoFinanceiro.PJ, TipoConta.CARTEIRA,
                BigDecimal.ZERO, LocalDate.of(2026, 1, 1)).getId();
        var categoria = categorias.cadastrar("Tributos " + UUID.randomUUID(), TipoCategoria.DESPESA).getId();
        String caminho = API + "/obrigacoes/" + id + "/apurar";
        String apuracao = """
                {"valor":"370.00","contaId":%d,"categoriaId":%d,"vencimento":"2027-01-20"}
                """.formatted(conta, categoria);
        var registrado = mvc.perform(post(caminho).contentType(APPLICATION_JSON).content(apuracao))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pendente").value("370.00")).andReturn().getResponse();
        long despesa = json.readTree(registrado.getContentAsString()).get("despesa").get("id").longValue();
        mvc.perform(post(caminho).contentType(APPLICATION_JSON).content(apuracao)).andExpect(status().isConflict());
        mvc.perform(post("/api/v1/lancamentos/" + despesa + "/liquidar").contentType(APPLICATION_JSON)
                .content("{\"valor\":\"369.00\",\"dataLiquidacao\":\"2027-01-20\"}")).andExpect(status().isOk());
        mvc.perform(get(API).param("mes", "2026-12")).andExpect(status().isOk())
                .andExpect(jsonPath("$.obrigacoes[?(@.id == " + id + ")].pago")
                        .value(org.hamcrest.Matchers.contains("369.00")));
        mvc.perform(get(API).param("mes", "2027-01")).andExpect(status().isOk())
                .andExpect(jsonPath("$.tributosPagos").value("369.00"));
        mvc.perform(get("/api/v1/lancamentos").param("contaId", conta.toString())).andExpect(status().isOk())
                .andExpect(jsonPath("$.registros.length()").value(1));
    }
}
