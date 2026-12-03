
package br.com.fincore.cadastros.presentation.dto;

import br.com.fincore.cadastros.domain.TipoCategoria;
import jakarta.validation.constraints.*;

public record CategoriaRequest(

        @NotBlank(message = "O nome da categoria é obrigatório.")
        @Size(max = 100)
        String nome,

        @NotNull(message = "O tipo da categoria é obrigatório.")
        TipoCategoria tipo

) {
}
