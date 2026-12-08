package br.com.fincore.movimentacoes.presentation.controller;

import br.com.fincore.movimentacoes.application.TransferenciaService;
import br.com.fincore.movimentacoes.presentation.dto.TransferenciaRequest;
import br.com.fincore.movimentacoes.presentation.dto.TransferenciaResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transferencias")
public class TransferenciaController {
    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TransferenciaResponse> cadastrar(@RequestHeader("Idempotency-Key") UUID chave,
                                                           @Valid @RequestBody TransferenciaRequest request) {
        var cadastro = service.cadastrar(chave, request.dados());
        var resposta = TransferenciaResponse.de(cadastro.registro());
        if (!cadastro.criado()) {
            return ResponseEntity.ok(resposta);
        }
        return ResponseEntity.created(URI.create("/api/v1/transferencias/" + resposta.id())).body(resposta);
    }

    @GetMapping("/{id}")
    public TransferenciaResponse buscar(@PathVariable Long id) {
        return TransferenciaResponse.de(service.buscar(id));
    }

    @GetMapping
    public List<TransferenciaResponse> listar(@RequestParam(required = false) Long origemId,
                                             @RequestParam(required = false) Long destinoId,
                                             @RequestParam(required = false) LocalDate inicio,
                                             @RequestParam(required = false) LocalDate fim) {
        return service.listar(origemId, destinoId, inicio, fim).stream().map(TransferenciaResponse::de).toList();
    }
}
