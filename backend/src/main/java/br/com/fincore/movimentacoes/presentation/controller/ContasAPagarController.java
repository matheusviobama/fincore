package br.com.fincore.movimentacoes.presentation.controller;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.ContasAPagarService;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.presentation.dto.ContasAPagarDto.*;
import br.com.fincore.shared.presentation.DecimalMonetario;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class ContasAPagarController {
    private final ContasAPagarService service;

    public ContasAPagarController(ContasAPagarService service) {
        this.service = service;
    }

    @GetMapping("/cartoes")
    public List<CartaoResponse> listarCartoes() {
        return service.listarCartoes().stream().map(CartaoResponse::de).toList();
    }

    @PostMapping("/cartoes")
    @ResponseStatus(HttpStatus.CREATED)
    public CartaoResponse criarCartao(@Valid @RequestBody CartaoRequest request) {
        return CartaoResponse.de(service.criarCartao(request.identificacao(), request.contexto()));
    }

    @PatchMapping("/cartoes/{id}/status")
    public CartaoResponse statusCartao(@PathVariable Long id, @Valid @RequestBody StatusCartaoRequest request) {
        return CartaoResponse.de(service.alterarStatusCartao(id, request.ativo()));
    }

    @PostMapping("/cartoes/{id}/faturas")
    @ResponseStatus(HttpStatus.CREATED)
    public ObrigacaoResponse criarFatura(@PathVariable Long id, @Valid @RequestBody FaturaRequest request) {
        return ObrigacaoResponse.de(service.criarFatura(id, request.referencia(), request.vencimento(),
                request.categoriaId(), request.contaId(), DecimalMonetario.ler(request.valor())));
    }

    @GetMapping("/contas-a-pagar")
    public List<ObrigacaoResponse> listarObrigacoes(@RequestParam(required = false) ContextoFinanceiro contexto,
                                                  @RequestParam(required = false) StatusLancamento status) {
        return service.listarObrigacoes(contexto, status).stream().map(ObrigacaoResponse::de).toList();
    }

    @PostMapping("/financiamentos")
    public ResponseEntity<FinanciamentoResponse> criarFinanciamento(@RequestHeader("Idempotency-Key") UUID chave,
                                                                   @Valid @RequestBody FinanciamentoRequest request) {
        var cadastro = service.criarFinanciamento(chave, request.dados());
        var resposta = FinanciamentoResponse.de(cadastro.contrato());
        return cadastro.criado() ? ResponseEntity.created(URI.create("/api/v1/financiamentos/" + resposta.id())).body(resposta)
                : ResponseEntity.ok(resposta);
    }

    @GetMapping("/financiamentos/{id}")
    public FinanciamentoResponse buscarFinanciamento(@PathVariable Long id) {
        return FinanciamentoResponse.de(service.buscarFinanciamento(id));
    }

    @GetMapping("/financiamentos/projecao")
    public List<ProjecaoResponse> projetar(@RequestParam LocalDate inicio,
                                         @RequestParam(required = false) ContextoFinanceiro contexto) {
        return service.projetar(inicio, contexto).stream().map(ProjecaoResponse::de).toList();
    }
}
