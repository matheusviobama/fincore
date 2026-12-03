
package br.com.fincore.cadastros.infrastructure;

import br.com.fincore.cadastros.domain.Categoria;
import br.com.fincore.cadastros.domain.TipoCategoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriaRepository
        extends JpaRepository<Categoria, Long> {

    List<Categoria> findByAtivoTrue();

    List<Categoria> findByTipoAndAtivoTrue(
            TipoCategoria tipo);

    boolean existsByNomeIgnoreCaseAndTipo(
            String nome,
            TipoCategoria tipo);

    boolean existsByNomeIgnoreCaseAndTipoAndIdNot(
            String nome,
            TipoCategoria tipo,
            Long id);

    List<Categoria> findAllByOrderByNomeAsc();

    List<Categoria> findByTipoOrderByNomeAsc(
            TipoCategoria tipo);

    List<Categoria> findByAtivoOrderByNomeAsc(
            boolean ativo);

    List<Categoria> findByTipoAndAtivoOrderByNomeAsc(
            TipoCategoria tipo,
            boolean ativo);
}
