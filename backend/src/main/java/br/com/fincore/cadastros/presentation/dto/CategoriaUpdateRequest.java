
package br.com.fincore.cadastros.presentation.dto;

import jakarta.validation.constraints.*;

public record CategoriaUpdateRequest(

        @NotBlank(message = "O nome da categoria é obrigatório.")
        @Size(max = 100)
        String nome

) {
}
