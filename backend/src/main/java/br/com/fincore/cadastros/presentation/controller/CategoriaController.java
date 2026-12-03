
package br.com.fincore.cadastros.presentation.controller;

import br.com.fincore.cadastros.application.CategoriaService;
import br.com.fincore.cadastros.domain.TipoCategoria;
import br.com.fincore.cadastros.presentation.dto.CategoriaRequest;
import br.com.fincore.cadastros.presentation.dto.CategoriaResponse;
import br.com.fincore.cadastros.presentation.dto.CategoriaUpdateRequest;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/categorias")
public class CategoriaController {

    private final CategoriaService service;

    public CategoriaController(CategoriaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<CategoriaResponse>> listar(
            @RequestParam(required = false)
            TipoCategoria tipo,

            @RequestParam(required = false)
            Boolean ativo) {

        List<CategoriaResponse> categorias =
                service.listar(tipo, ativo)
                        .stream()
                        .map(CategoriaResponse::from)
                        .toList();

        return ResponseEntity.ok(categorias);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoriaResponse> buscarPorId(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                CategoriaResponse.from(
                        service.buscarPorId(id)
                )
        );
    }

    @PostMapping
    public ResponseEntity<CategoriaResponse> cadastrar(
            @Valid @RequestBody CategoriaRequest request) {

        CategoriaResponse response =
                CategoriaResponse.from(
                        service.cadastrar(
                                request.nome(),
                                request.tipo()
                        )
                );

        URI location = URI.create(
                "/api/v1/categorias/" + response.id()
        );

        return ResponseEntity.created(location)
                .body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoriaResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody CategoriaUpdateRequest request) {

        return ResponseEntity.ok(
                CategoriaResponse.from(
                        service.atualizar(
                                id,
                                request.nome()
                        )
                )
        );
    }

    @PatchMapping("/{id}/ativar")
    public ResponseEntity<CategoriaResponse> ativar(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                CategoriaResponse.from(
                        service.ativar(id)
                )
        );
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<CategoriaResponse> inativar(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                CategoriaResponse.from(
                        service.inativar(id)
                )
        );
    }
}
