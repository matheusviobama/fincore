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
class CategoriaControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    private static final String URL = "/api/v1/categorias";

    private static final String CATEGORIA_JSON = """
            {
                "nome": "Categoria API Teste",
                "tipo": "DESPESA"
            }
            """;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .build();
    }

    private String cadastrarCategoria(String json) throws Exception {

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
    void deveCadastrarCategoria() throws Exception {

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CATEGORIA_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome")
                        .value("Categoria API Teste"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    // TESTE 02 - Listagem

    @Test
    void deveListarCategorias() throws Exception {

        cadastrarCategoria(CATEGORIA_JSON);

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Categoria API Teste')]"
                ).isNotEmpty());
    }

    // TESTE 03 - Consulta por ID

    @Test
    void deveBuscarCategoriaPorId() throws Exception {

        String id = cadastrarCategoria(CATEGORIA_JSON);

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome")
                        .value("Categoria API Teste"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    // TESTE 04 - Atualizacao

    @Test
    void deveAtualizarCategoria() throws Exception {

        String id = cadastrarCategoria(CATEGORIA_JSON);

        String atualizacao = """
                {
                    "nome": "Categoria Atualizada"
                }
                """;

        mockMvc.perform(put(URL + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(atualizacao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome")
                        .value("Categoria Atualizada"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.ativo").value(true));

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome")
                        .value("Categoria Atualizada"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    // TESTE 05 - Inativacao

    @Test
    void deveInativarCategoria() throws Exception {

        String id = cadastrarCategoria(CATEGORIA_JSON);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    // TESTE 06 - Reativacao

    @Test
    void deveReativarCategoria() throws Exception {

        String id = cadastrarCategoria(CATEGORIA_JSON);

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

    // TESTE 07 - Filtro por tipo

    @Test
    void deveFiltrarCategoriasPorTipo() throws Exception {

        cadastrarCategoria(CATEGORIA_JSON);

        String categoriaReceita = CATEGORIA_JSON
                .replace(
                        "Categoria API Teste",
                        "Categoria Receita Teste"
                )
                .replace("\"DESPESA\"", "\"RECEITA\"");

        cadastrarCategoria(categoriaReceita);

        mockMvc.perform(get(URL)
                        .param("tipo", "DESPESA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Categoria API Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.tipo == 'RECEITA')]"
                ).isEmpty());

        mockMvc.perform(get(URL)
                        .param("tipo", "RECEITA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Categoria Receita Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.tipo == 'DESPESA')]"
                ).isEmpty());
    }

    // TESTE 08 - Filtro por status

    @Test
    void deveFiltrarCategoriasPorStatus() throws Exception {

        cadastrarCategoria(CATEGORIA_JSON);

        String categoriaInativa = CATEGORIA_JSON
                .replace(
                        "Categoria API Teste",
                        "Categoria Inativa Teste"
                );

        String id = cadastrarCategoria(categoriaInativa);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get(URL)
                        .param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Categoria API Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.ativo == false)]"
                ).isEmpty());

        mockMvc.perform(get(URL)
                        .param("ativo", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Categoria Inativa Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.ativo == true)]"
                ).isEmpty());
    }

    // TESTE 09 - Filtros combinados

    @Test
    void deveFiltrarCategoriasPorTipoEStatus() throws Exception {

        cadastrarCategoria(CATEGORIA_JSON);

        String categoriaReceita = CATEGORIA_JSON
                .replace(
                        "Categoria API Teste",
                        "Categoria Receita Teste"
                )
                .replace("\"DESPESA\"", "\"RECEITA\"");

        cadastrarCategoria(categoriaReceita);

        String categoriaInativa = CATEGORIA_JSON
                .replace(
                        "Categoria API Teste",
                        "Categoria Despesa Inativa"
                );

        String id = cadastrarCategoria(categoriaInativa);

        mockMvc.perform(patch(URL + "/" + id + "/inativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        mockMvc.perform(get(URL)
                        .param("tipo", "DESPESA")
                        .param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$[?(@.nome == 'Categoria API Teste')]"
                ).isNotEmpty())
                .andExpect(jsonPath(
                        "$[?(@.tipo == 'RECEITA')]"
                ).isEmpty())
                .andExpect(jsonPath(
                        "$[?(@.ativo == false)]"
                ).isEmpty());
    }

    // TESTE 10 - Categoria inexistente

    @Test
    void deveRetornar404ParaCategoriaInexistente()
            throws Exception {

        mockMvc.perform(get(URL + "/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo")
                        .value("CADASTRO_NAO_ENCONTRADO"));
    }

    // TESTE 11 - Cadastro duplicado

    @Test
    void deveRetornar409ParaCategoriaDuplicada()
            throws Exception {

        cadastrarCategoria(CATEGORIA_JSON);

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CATEGORIA_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo")
                        .value("CADASTRO_DUPLICADO"));
    }

    // TESTE 12 - Duplicidade na atualizacao

    @Test
    void deveRetornar409AoAtualizarCategoriaComNomeDuplicado()
            throws Exception {

        cadastrarCategoria(CATEGORIA_JSON);

        String segundaCategoria = CATEGORIA_JSON
                .replace(
                        "Categoria API Teste",
                        "Segunda Categoria"
                );

        String id = cadastrarCategoria(segundaCategoria);

        String atualizacao = """
                {
                    "nome": "Categoria API Teste"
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
                .andExpect(jsonPath("$.nome")
                        .value("Segunda Categoria"))
                .andExpect(jsonPath("$.tipo").value("DESPESA"));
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
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.tipo").exists());
    }
}