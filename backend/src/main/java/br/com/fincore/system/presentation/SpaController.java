package br.com.fincore.system.presentation;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class SpaController {

    @GetMapping({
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
    String page() {
        return "forward:/index.html";
    }
}