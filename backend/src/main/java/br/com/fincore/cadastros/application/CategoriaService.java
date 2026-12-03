
package br.com.fincore.cadastros.application;

import br.com.fincore.cadastros.domain.Categoria;
import br.com.fincore.cadastros.domain.TipoCategoria;
import br.com.fincore.cadastros.infrastructure.CategoriaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository repository;

    public CategoriaService(CategoriaRepository repository) {
        this.repository = repository;
    }

    public List<Categoria> listar(
            TipoCategoria tipo,
            Boolean ativo) {

        if (tipo != null && ativo != null) {
            return repository
                    .findByTipoAndAtivoOrderByNomeAsc(tipo, ativo);
        }

        if (tipo != null) {
            return repository
                    .findByTipoOrderByNomeAsc(tipo);
        }

        if (ativo != null) {
            return repository
                    .findByAtivoOrderByNomeAsc(ativo);
        }

        return repository.findAllByOrderByNomeAsc();
    }

    public Categoria buscarPorId(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new CadastroNaoEncontradoException(
                                "Categoria não encontrada."));
    }

    @Transactional
    public Categoria cadastrar(
            String nome,
            TipoCategoria tipo) {

        Categoria categoria = new Categoria(nome, tipo);

        if (repository.existsByNomeIgnoreCaseAndTipo(
                categoria.getNome(), tipo)) {

            throw new CadastroDuplicadoException(
                    "Já existe uma categoria com esse nome e tipo.");
        }

        return repository.saveAndFlush(categoria);
    }

    @Transactional
    public Categoria atualizar(
            Long id,
            String nome) {

        Categoria categoria = buscarPorId(id);

        String nomeNormalizado =
                nome == null ? null : nome.strip();

        if (repository.existsByNomeIgnoreCaseAndTipoAndIdNot(
                nomeNormalizado,
                categoria.getTipo(),
                id)) {

            throw new CadastroDuplicadoException(
                    "Já existe outra categoria com esse nome e tipo.");
        }

        categoria.atualizar(nome);

        return repository.saveAndFlush(categoria);
    }

    @Transactional
    public Categoria ativar(Long id) {

        Categoria categoria = buscarPorId(id);

        categoria.ativar();

        return repository.saveAndFlush(categoria);
    }

    @Transactional
    public Categoria inativar(Long id) {

        Categoria categoria = buscarPorId(id);

        categoria.inativar();

        return repository.saveAndFlush(categoria);
    }
}
