package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.application.ContasAPagarService;
import br.com.fincore.shared.presentation.DecimalMonetario;
import jakarta.validation.constraints.*;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public final class ContasAPagarDto {
    private ContasAPagarDto() {}

    public record CartaoRequest(@NotBlank @Size(max = 100) String identificacao, @NotNull ContextoFinanceiro contexto) {}

    public record StatusCartaoRequest(@NotNull Boolean ativo) {}

    public record CartaoResponse(Long id, String identificacao, ContextoFinanceiro contexto, boolean ativo) {
        public static CartaoResponse de(ContasAPagarService.Cartao cartao) {
            return new CartaoResponse(cartao.id(), cartao.identificacao(), cartao.contexto(), cartao.ativo());
        }
    }

    public record FaturaRequest(@NotNull YearMonth referencia, @NotNull LocalDate vencimento,
                                @NotNull @Positive Long categoriaId, @NotNull @Positive Long contaId,
                                @NotNull JsonNode valor) {}

    public record FinanciamentoRequest(@NotBlank @Size(max = 160) String descricao, @NotNull ContextoFinanceiro contexto,
                                       @NotNull JsonNode valorParcela, @NotNull @Positive Long categoriaId,
                                       @NotNull @Positive Long contaId, @NotNull @Min(1) @Max(1200) Integer quantidadeParcelas,
                                       @NotNull LocalDate proximoVencimento,
                                       @NotNull @Size(max = 1199) List<@NotNull LocalDate> demaisVencimentos) {
        public ContasAPagarService.DadosFinanciamento dados() {
            return new ContasAPagarService.DadosFinanciamento(descricao, contexto, DecimalMonetario.ler(valorParcela),
                    categoriaId, contaId, quantidadeParcelas, proximoVencimento, demaisVencimentos);
        }
    }

    public record ObrigacaoResponse(Long id, Long cartaoId, String referencia, Long financiamentoId,
                                    Integer numeroParcela, LancamentoResponse lancamento) {
        public static ObrigacaoResponse de(ContasAPagarService.Obrigacao obrigacao) {
            return new ObrigacaoResponse(obrigacao.id(), obrigacao.cartaoId(),
                    obrigacao.referencia() == null ? null : obrigacao.referencia().toString(), obrigacao.financiamentoId(),
                    obrigacao.numeroParcela(), LancamentoResponse.de(obrigacao.lancamento()));
        }
    }

    public record FinanciamentoResponse(Long id, String descricao, ContextoFinanceiro contexto, String valorParcela,
                                        long parcelasRestantes, LocalDate proximoVencimento, List<ObrigacaoResponse> parcelas) {
        public static FinanciamentoResponse de(ContasAPagarService.Contrato contrato) {
            return new FinanciamentoResponse(contrato.id(), contrato.descricao(), contrato.contexto(),
                    contrato.valorParcela().toPlainString(), contrato.parcelasRestantes(), contrato.proximoVencimento(),
                    contrato.parcelas().stream().map(ObrigacaoResponse::de).toList());
        }
    }

    public record ProjecaoResponse(String mes, ContextoFinanceiro contexto, String valor) {
        public static ProjecaoResponse de(ContasAPagarService.Projecao projecao) {
            return new ProjecaoResponse(projecao.mes().toString(), projecao.contexto(), projecao.valor().toPlainString());
        }
    }
}
