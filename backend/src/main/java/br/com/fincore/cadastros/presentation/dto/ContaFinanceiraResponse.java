
package br.com.fincore.cadastros.presentation.dto;

import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.cadastros.domain.TipoConta;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ContaFinanceiraResponse(

        Long id,
        String nome,
        ContextoFinanceiro contexto,
        TipoConta tipo,
        String saldoInicial,
        LocalDate dataSaldoInicial,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm

) {

    public static ContaFinanceiraResponse from(
            ContaFinanceira conta) {

        return new ContaFinanceiraResponse(
                conta.getId(),
                conta.getNome(),
                conta.getContexto(),
                conta.getTipo(),
                conta.getSaldoInicial().toPlainString(),
                conta.getDataSaldoInicial(),
                conta.isAtivo(),
                conta.getCriadoEm(),
                conta.getAtualizadoEm()
        );
    }
}
