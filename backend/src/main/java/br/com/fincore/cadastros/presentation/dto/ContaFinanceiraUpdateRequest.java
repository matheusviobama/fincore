
package br.com.fincore.cadastros.presentation.dto;

import br.com.fincore.cadastros.domain.TipoConta;
import jakarta.validation.constraints.*;

public record ContaFinanceiraUpdateRequest(

        @NotBlank(message = "O nome da conta é obrigatório.")
        @Size(max = 100)
        String nome,

        @NotNull(message = "O tipo da conta é obrigatório.")
        TipoConta tipo

) {
}
