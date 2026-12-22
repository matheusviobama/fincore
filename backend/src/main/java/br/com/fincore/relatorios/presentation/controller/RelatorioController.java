package br.com.fincore.relatorios.presentation.controller;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.relatorios.application.RelatorioFinanceiroService;
import br.com.fincore.relatorios.presentation.RelatorioCsv;
import br.com.fincore.relatorios.presentation.dto.RelatorioResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/v1/relatorios")
public class RelatorioController {
    private final RelatorioFinanceiroService service;

    public RelatorioController(RelatorioFinanceiroService service) {
        this.service = service;
    }

    @GetMapping
    public RelatorioResponse consultar(
            @RequestParam YearMonth mes,
            @RequestParam(required = false) ContextoFinanceiro contexto,
            @RequestParam(required = false) LocalDate referencia,
            @RequestParam(defaultValue = "30") int diasProximos,
            @RequestParam(defaultValue = "false") boolean somenteContasAtivas) {

        return RelatorioResponse.de(service.consultar(
                mes,
                contexto,
                referencia == null ? LocalDate.now() : referencia,
                diasProximos,
                somenteContasAtivas));
    }

    @GetMapping(value = "/csv", produces = "text/csv")
    public ResponseEntity<String> csv(
            @RequestParam YearMonth mes,
            @RequestParam(required = false) ContextoFinanceiro contexto,
            @RequestParam(required = false) LocalDate referencia,
            @RequestParam(defaultValue = "30") int diasProximos,
            @RequestParam(defaultValue = "false") boolean somenteContasAtivas) {

        var relatorio = consultar(mes, contexto, referencia,
                diasProximos, somenteContasAtivas);

        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("fincore-" + mes + ".csv")
                                .build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(RelatorioCsv.exportar(relatorio));
    }
}