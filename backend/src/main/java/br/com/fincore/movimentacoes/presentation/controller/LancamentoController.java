package br.com.fincore.movimentacoes.presentation.controller;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.LancamentoService;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import br.com.fincore.movimentacoes.presentation.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/lancamentos")
public class LancamentoController {
    private final LancamentoService service;

    public LancamentoController(LancamentoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<LancamentoResponse> criar(@Valid @RequestBody LancamentoRequest request) {
        if (request.tipo() == null) {
            throw new IllegalArgumentException("Informe o tipo do lançamento.");
        }
        var resposta = LancamentoResponse.de(service.criar(request.tipo(), request.dados()));
        return ResponseEntity.created(URI.create("/api/v1/lancamentos/" + resposta.id())).body(resposta);
    }

    @GetMapping("/{id}")
    public LancamentoResponse buscar(@PathVariable Long id) {
        return LancamentoResponse.de(service.buscar(id));
    }

    @GetMapping
    public LancamentosResponse listar(@RequestParam(required = false) TipoLancamento tipo,
                                           @RequestParam(required = false) ContextoFinanceiro contexto,
                                           @RequestParam(required = false) Long categoriaId,
                                           @RequestParam(required = false) Long contaId,
                                           @RequestParam(required = false) StatusLancamento status,
                                           @RequestParam(required = false) LocalDate inicio,
                                           @RequestParam(required = false) LocalDate fim,
                                           @RequestParam(required = false) String descricao) {
        return LancamentosResponse.de(service.listar(tipo, contexto, categoriaId, contaId, status, inicio, fim, descricao));
    }

    @PutMapping("/{id}")
    public LancamentoResponse atualizar(@PathVariable Long id, @Valid @RequestBody LancamentoRequest request) {
        return LancamentoResponse.de(service.atualizar(id, request.dados()));
    }

    @PatchMapping("/{id}/cancelar")
    public LancamentoResponse cancelar(@PathVariable Long id) {
        return LancamentoResponse.de(service.cancelar(id));
    }

    @PostMapping("/{id}/liquidar")
    public LancamentoResponse liquidar(@PathVariable Long id, @Valid @RequestBody LiquidacaoRequest request) {
        return LancamentoResponse.de(service.liquidar(id, request.valorDecimal(), request.dataLiquidacao()));
    }
}
