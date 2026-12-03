
package br.com.fincore.cadastros.presentation.dto;

import br.com.fincore.cadastros.domain.Categoria;
import br.com.fincore.cadastros.domain.TipoCategoria;

import java.time.LocalDateTime;

public record CategoriaResponse(

        Long id,
        String nome,
        TipoCategoria tipo,
        boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm

) {

    public static CategoriaResponse from(
            Categoria categoria) {

        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNome(),
                categoria.getTipo(),
                categoria.isAtivo(),
                categoria.getCriadoEm(),
                categoria.getAtualizadoEm()
        );
    }
}
