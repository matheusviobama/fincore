package br.com.fincore.cadastros.presentation.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ContaFinanceiraControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    private static final String URL = "/api/v1/contas";

    private static final String CONTA_JSON = """
            {
                "nome": "Conta API Teste",
                "contexto": "PF",
                "tipo": "CONTA_CORRENTE",
                "saldoInicial": "1000.00",
                "dataSaldoInicial": "2026-12-01"
            }
            """;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .build();
    }

    private String cadastrarConta(String json) throws Exception {

        String location = mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn()
                .getResponse()
                .getHeader("Location");

        return location.substring(location.lastIndexOf("/") + 1);
    }

    // TESTE 01 - Cadastro

    @Test
    void deveCadastrarConta() throws Exception {

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTA_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Conta API Teste"))
                .andExpect(jsonPath("$.contexto").value("PF"))
                .andExpect(jsonPath("$.tipo").value("CONTA_CORRENTE"))
                .andExpect(jsonPath("$.saldoInicial").value("1000.00"))
                .andExpect(jsonPath("$.dataSaldoInicial").value("2026-12-01"))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    // TESTE 02 - Listagem

    @Test
    void deveListarContas() throws Exception {

        cadastrarConta(CONTA_JSON);

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Conta API Teste')]"
                ).isNotEmpty());
    }

    // TESTE 03 - Consulta por ID

    @Test
    void deveBuscarContaPorId() throws Exception {

        String id = cadastrarConta(CONTA_JSON);

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Conta API Teste"))
                .andExpect(jsonPath("$.contexto").value("PF"))
                .andExpect(jsonPath("$.tipo").value("CONTA_CORRENTE"))
                .andExpect(jsonPath("$.saldoInicial").value("1000.00"))
                .andExpect(jsonPath("$.dataSaldoInicial").value("2026-12-01"))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    // TESTE 04 - Atualizacao

    @Test
    void deveAtualizarConta() throws Exception {

        String id = cadastrarConta(CONTA_JSON);

        String atualizacao = """
                {
                    "nome": "Conta Atualizada",
                    "tipo": "POUPANCA"
                }
                """;

        mockMvc.perform(put(URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Conta Atualizada"))
                .andExpect(jsonPath("$.tipo").value("POUPANCA"))
                .andExpect(jsonPath("$.contexto").value("PF"))
                .andExpect(jsonPath("$.saldoInicial").value("1000.00"))
                .andExpect(jsonPath("$.dataSaldoInicial").value("2026-12-01"))
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Conta Atualizada"))
                .andExpect(jsonPath("$.tipo").value("POUPANCA"))
                .andExpect(jsonPath("$.contexto").value("PF"))
                .andExpect(jsonPath("$.saldoInicial").value("1000.00"))
                .andExpect(jsonPath("$.dataSaldoInicial").value("2026-12-01"));
    }

    // TESTE 05 - Inativacao

    @Test
    void deveInativarConta() throws Exception {

        String id = cadastrarConta(CONTA_JSON);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    // TESTE 06 - Reativacao

    @Test
    void deveReativarConta() throws Exception {

        String id = cadastrarConta(CONTA_JSON);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(patch(URL + "/" + id + "/ativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
    }

    // TESTE 07 - Filtro por contexto

    @Test
    void deveFiltrarContasPorContexto() throws Exception {

        cadastrarConta(CONTA_JSON);

        String contaPJ = CONTA_JSON
                .replace("Conta API Teste", "Conta PJ Teste")
                .replace("\"PF\"", "\"PJ\"");

        cadastrarConta(contaPJ);

        mockMvc.perform(get(URL)
                        .param("contexto", "PF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Conta API Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.contexto == 'PJ')]"
                ).isEmpty());

        mockMvc.perform(get(URL)
                        .param("contexto", "PJ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Conta PJ Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.contexto == 'PF')]"
                ).isEmpty());
    }

    // TESTE 08 - Filtro por status

    @Test
    void deveFiltrarContasPorStatus() throws Exception {

        cadastrarConta(CONTA_JSON);

        String contaInativa = CONTA_JSON
                .replace("Conta API Teste", "Conta Inativa Teste");

        String id = cadastrarConta(contaInativa);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk());

        mockMvc.perform(get(URL)
                        .param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Conta API Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.ativo == false)]"
                ).isEmpty());

        mockMvc.perform(get(URL)
                        .param("ativo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Conta Inativa Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.ativo == true)]"
                ).isEmpty());
    }

    // TESTE 09 - Filtros combinados

    @Test
    void deveFiltrarContasPorContextoEStatus() throws Exception {

        cadastrarConta(CONTA_JSON);

        String contaPJ = CONTA_JSON
                .replace("Conta API Teste", "Conta PJ Teste")
                .replace("\"PF\"", "\"PJ\"");

        cadastrarConta(contaPJ);

        String contaInativa = CONTA_JSON
                .replace("Conta API Teste", "Conta PF Inativa");

        String id = cadastrarConta(contaInativa);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk());

        mockMvc.perform(get(URL)
                        .param("contexto", "PF")
                        .param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Conta API Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.contexto == 'PJ')]"
                ).isEmpty())
                .andExpect(jsonPath(
                        "$[?(@.ativo == false)]"
                ).isEmpty());
    }

    // TESTE 10 - Conta inexistente

    @Test
    void deveRetornar404ParaContaInexistente() throws Exception {

        mockMvc.perform(get(URL + "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo")
                        .value("CADASTRO_NAO_ENCONTRADO"));
    }

    // TESTE 11 - Cadastro duplicado

    @Test
    void deveRetornar409ParaContaDuplicada() throws Exception {

        cadastrarConta(CONTA_JSON);

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONTA_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo")
                        .value("CADASTRO_DUPLICADO"));
    }

    // TESTE 12 - Duplicidade na atualizacao

    @Test
    void deveRetornar409AoAtualizarContaComNomeDuplicado()
            throws Exception {

        cadastrarConta(CONTA_JSON);

        String segundaConta = CONTA_JSON
                .replace("Conta API Teste", "Segunda Conta");

        String id = cadastrarConta(segundaConta);

        String atualizacao = """
                {
                    "nome": "Conta API Teste",
                    "tipo": "CONTA_CORRENTE"
                }
                """;

        mockMvc.perform(put(URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacao))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo")
                        .value("CADASTRO_DUPLICADO"));

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Segunda Conta"));
    }

    // TESTE 13 - Dados invalidos

    @Test
    void deveRetornar400ParaDadosInvalidos() throws Exception {

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo")
                        .value("ERRO_VALIDACAO"))
                .andExpect(jsonPath("$.erros.nome").exists());
    }
}