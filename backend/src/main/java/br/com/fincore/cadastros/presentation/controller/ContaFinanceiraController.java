
package br.com.fincore.cadastros.presentation.controller;

import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.cadastros.presentation.dto.ContaFinanceiraRequest;
import br.com.fincore.cadastros.presentation.dto.ContaFinanceiraResponse;
import br.com.fincore.cadastros.presentation.dto.ContaFinanceiraUpdateRequest;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/contas")
public class ContaFinanceiraController {

    private final ContaFinanceiraService service;

    public ContaFinanceiraController(
            ContaFinanceiraService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<ContaFinanceiraResponse>> listar(
            @RequestParam(required = false)
            ContextoFinanceiro contexto,

            @RequestParam(required = false)
            Boolean ativo) {

        List<ContaFinanceiraResponse> contas =
                service.listar(contexto, ativo)
                        .stream()
                        .map(ContaFinanceiraResponse::from)
                        .toList();

        return ResponseEntity.ok(contas);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContaFinanceiraResponse> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ContaFinanceiraResponse.from(
                        service.buscarPorId(id)
                )
        );
    }

    @PostMapping
    public ResponseEntity<ContaFinanceiraResponse> cadastrar(
            @Valid @RequestBody ContaFinanceiraRequest request) {

        ContaFinanceiraResponse response =
                ContaFinanceiraResponse.from(
                        service.cadastrar(
                                request.nome(),
                                request.contexto(),
                                request.tipo(),
                                new BigDecimal(request.saldoInicial()),
                                request.dataSaldoInicial()
                        )
                );

        URI location = URI.create(
                "/api/v1/contas/" + response.id()
        );

        return ResponseEntity.created(location)
                .body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ContaFinanceiraResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody
            ContaFinanceiraUpdateRequest request) {

        return ResponseEntity.ok(
                ContaFinanceiraResponse.from(
                        service.atualizar(
                                id,
                                request.nome(),
                                request.tipo()
                        )
                )
        );
    }

    @PatchMapping("/{id}/ativar")
    public ResponseEntity<ContaFinanceiraResponse> ativar(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ContaFinanceiraResponse.from(
                        service.ativar(id)
                )
        );
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<ContaFinanceiraResponse> inativar(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ContaFinanceiraResponse.from(
                        service.inativar(id)
                )
        );
    }
}
