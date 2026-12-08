package br.com.fincore.empresa.presentation.controller;

import br.com.fincore.empresa.application.EmpresaService;
import br.com.fincore.empresa.presentation.dto.EmpresaDto.*;
import br.com.fincore.shared.presentation.DecimalMonetario;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/v1/empresa")
public class EmpresaController {
    private final EmpresaService service;

    public EmpresaController(EmpresaService service) {
        this.service = service;
    }

    @GetMapping
    public MesResponse consultar(@RequestParam YearMonth mes) {
        return MesResponse.de(service.consultar(mes));
    }

    @GetMapping("/parametros")
    public List<ParametroResponse> parametros() {
        return service.parametros().stream().map(ParametroResponse::de).toList();
    }

    @PostMapping("/parametros")
    @ResponseStatus(HttpStatus.CREATED)
    public ParametroResponse cadastrar(@Valid @RequestBody ParametroRequest request) {
        return ParametroResponse.de(service.cadastrar(request.dados()));
    }

    @PostMapping("/pro-labore")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse proLabore(@Valid @RequestBody ProLaboreRequest request) {
        return RegistroResponse.de(service.proLabore(request.mes(), request.referencia(), DecimalMonetario.ler(request.bruto())));
    }

    @PostMapping("/tributos")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse registrarTributo(@Valid @RequestBody TributoRequest request) {
        return RegistroResponse.de(service.registrarTributo(request.mes(), request.tipo(), request.referencia()));
    }

    @PostMapping("/estimativas")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponse estimar(@Valid @RequestBody EstimativaRequest request) {
        var base = request.base() == null || request.base().isNull() ? null : DecimalMonetario.ler(request.base());
        return RegistroResponse.de(service.estimar(request.mes(), request.parametroId(), request.referencia(),
                request.proLaboreId(), base, DecimalMonetario.ler(request.referenciaCalculo())));
    }

    @PostMapping("/obrigacoes/{id}/apurar")
    public RegistroResponse apurar(@PathVariable Long id, @Valid @RequestBody ApuracaoRequest request) {
        return RegistroResponse.de(service.apurar(id, DecimalMonetario.ler(request.valor()), request.categoriaId(),
                request.contaId(), request.vencimento()));
    }
}
