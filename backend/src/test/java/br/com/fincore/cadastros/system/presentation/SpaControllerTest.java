package br.com.fincore.cadastros.system.presentation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class SpaControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .build();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/dashboard",
            "/contas",
            "/categorias",
            "/receitas",
            "/despesas",
            "/transferencias",
            "/contas-a-pagar",
            "/empresa",
            "/relatorios",
            "/configuracoes"
    })
    void deveEncaminharRotasAngularParaIndexHtml(String rota)
            throws Exception {

        mockMvc.perform(get(rota))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));
    }

    @Test
    void deveRetornar404ParaApiInexistente()
            throws Exception {

        mockMvc.perform(get("/api/v1/rota-inexistente"))
                .andExpect(status().isNotFound());
    }
}