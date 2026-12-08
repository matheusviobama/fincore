package br.com.fincore.empresa.presentation.dto;

import br.com.fincore.empresa.application.EmpresaService;
import br.com.fincore.empresa.domain.ParametrosTributarios;
import br.com.fincore.empresa.domain.TipoObrigacaoPj;
import br.com.fincore.movimentacoes.presentation.dto.LancamentoResponse;
import br.com.fincore.movimentacoes.presentation.dto.TransferenciaResponse;
import br.com.fincore.shared.presentation.DecimalMonetario;
import jakarta.validation.constraints.*;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public final class EmpresaDto {
    private EmpresaDto() {}

    public record ParametroRequest(@NotNull TipoObrigacaoPj tipo, @NotBlank @Size(max = 120) String identificacao,
                                   @NotNull YearMonth inicio, @NotNull YearMonth fim, @NotBlank String percentual,
                                   @NotNull JsonNode deducao, @NotNull JsonNode faixaInicial, @NotNull JsonNode faixaFinal) {
        public ParametrosTributarios dados() {
            if (!percentual.matches("[0-9]{1,3}(\\.[0-9]{1,6})?")) {
                throw new IllegalArgumentException("Informe o percentual em formato decimal.");
            }
            return new ParametrosTributarios(null, tipo, identificacao.strip(), inicio.atDay(1), fim.atDay(1),
                    new BigDecimal(percentual), DecimalMonetario.ler(deducao),
                    DecimalMonetario.ler(faixaInicial), DecimalMonetario.ler(faixaFinal));
        }
    }

    public record ParametroResponse(Long id, TipoObrigacaoPj tipo, String identificacao, String inicio, String fim,
                                    String percentual, String deducao, String faixaInicial, String faixaFinal) {
        public static ParametroResponse de(ParametrosTributarios p) {
            return new ParametroResponse(p.id(), p.tipo(), p.identificacao(), YearMonth.from(p.inicio()).toString(),
                    YearMonth.from(p.fim()).toString(), decimal(p.percentual()), decimal(p.deducao()),
                    decimal(p.faixaInicial()), decimal(p.faixaFinal()));
        }
    }

    public record ProLaboreRequest(@NotNull YearMonth mes, @NotBlank @Size(max = 100) String referencia,
                                    @NotNull JsonNode bruto) {}

    public record TributoRequest(@NotNull YearMonth mes, @NotNull TipoObrigacaoPj tipo,
                                 @NotBlank @Size(max = 100) String referencia) {}

    public record EstimativaRequest(@NotNull YearMonth mes, @NotNull @Positive Long parametroId,
                                     @Size(max = 100) String referencia, @Positive Long proLaboreId,
                                     JsonNode base, @NotNull JsonNode referenciaCalculo) {}

    public record ApuracaoRequest(@NotNull JsonNode valor, @Positive Long categoriaId, @Positive Long contaId,
                                   LocalDate vencimento) {}

    public record RegistroResponse(Long id, TipoObrigacaoPj tipo, String mes, String referencia, Long parametroId,
                                   String base, String estimado, String apurado, String pago, String pendente,
                                   LancamentoResponse despesa) {
        public static RegistroResponse de(EmpresaService.Registro registro) {
            var o = registro.obrigacao();
            var despesa = registro.despesa();
            var pago = despesa == null ? null : despesa.valorLiquidado();
            var pendente = pago == null ? o.apurado() : BigDecimal.ZERO.setScale(2);
            return new RegistroResponse(o.id(), o.tipo(), YearMonth.from(o.mes()).toString(), o.referencia(),
                    o.parametroId(), decimal(o.base()), decimal(o.estimado()), decimal(o.apurado()),
                    decimal(pago), decimal(pendente), despesa == null ? null : LancamentoResponse.de(despesa));
        }
    }

    public record MesResponse(String faturamento, String recebido, String despesasPagas, String tributosPagos,
                              String resultadoCaixa, List<RegistroResponse> obrigacoes, List<TransferenciaResponse> transferencias) {
        public static MesResponse de(EmpresaService.Mes mes) {
            return new MesResponse(decimal(mes.faturamento()), decimal(mes.recebido()), decimal(mes.despesasPagas()),
                    decimal(mes.tributosPagos()), decimal(mes.resultadoCaixa()),
                    mes.obrigacoes().stream().map(RegistroResponse::de).toList(),
                    mes.transferencias().stream().map(TransferenciaResponse::de).toList());
        }
    }

    private static String decimal(BigDecimal valor) {
        return valor == null ? null : valor.toPlainString();
    }
}
