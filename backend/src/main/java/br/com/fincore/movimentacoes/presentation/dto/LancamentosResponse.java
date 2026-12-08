package br.com.fincore.movimentacoes.presentation.dto;

import br.com.fincore.movimentacoes.application.ResumoLancamentos;

import java.util.List;

public record LancamentosResponse(List<LancamentoResponse> registros, String previsto, String liquidado, String pendente) {
    public static LancamentosResponse de(ResumoLancamentos resumo) {
        return new LancamentosResponse(resumo.registros().stream().map(LancamentoResponse::de).toList(),
                resumo.previsto().toPlainString(), resumo.liquidado().toPlainString(), resumo.pendente().toPlainString());
    }
}
