
package br.com.fincore.cadastros.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.cadastros.domain.TipoConta;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record ContaFinanceiraRequest(

        @NotBlank(message = "O nome da conta é obrigatório.")
        @Size(max = 100)
        String nome,

        @NotNull(message = "O contexto financeiro é obrigatório.")
        ContextoFinanceiro contexto,

        @NotNull(message = "O tipo da conta é obrigatório.")
        TipoConta tipo,

        @NotBlank(message = "O saldo inicial é obrigatório.")
        @Pattern(
                regexp = "-?\\d{1,17}(\\.\\d{1,2})?",
                message = "Informe um saldo monetário válido."
        )
        String saldoInicial,

        @NotNull(message = "A data do saldo inicial é obrigatória.")
        LocalDate dataSaldoInicial

) {
}
