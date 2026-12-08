
package br.com.fincore.cadastros.application;

import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.cadastros.domain.TipoConta;
import br.com.fincore.cadastros.infrastructure.ContaFinanceiraRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ContaFinanceiraService {

    private final ContaFinanceiraRepository repository;

    public ContaFinanceiraService(
            ContaFinanceiraRepository repository) {
        this.repository = repository;
    }

    public List<ContaFinanceira> listar(
            ContextoFinanceiro contexto,
            Boolean ativo) {

        if (contexto != null && ativo != null) {
            return repository
                    .findByContextoAndAtivoOrderByNomeAsc(
                            contexto, ativo);
        }

        if (contexto != null) {
            return repository
                    .findByContextoOrderByNomeAsc(contexto);
        }

        if (ativo != null) {
            return repository
                    .findByAtivoOrderByNomeAsc(ativo);
        }

        return repository.findAllByOrderByNomeAsc();
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public ContaFinanceira bloquearPorId(Long id) {
        return repository.bloquearPorId(id).orElseThrow(() ->
                new CadastroNaoEncontradoException("Conta financeira não encontrada."));
    }

    public ContaFinanceira buscarPorId(Long id) {

        return repository.findById(id)
                .orElseThrow(() ->
                        new CadastroNaoEncontradoException(
                                "Conta financeira não encontrada."));
    }

    @Transactional
    public ContaFinanceira cadastrar(
            String nome,
            ContextoFinanceiro contexto,
            TipoConta tipo,
            BigDecimal saldoInicial,
            LocalDate dataSaldoInicial) {

        ContaFinanceira conta = new ContaFinanceira(
                nome,
                contexto,
                tipo,
                saldoInicial,
                dataSaldoInicial
        );

        if (repository.existsByNomeIgnoreCaseAndContexto(
                conta.getNome(), contexto)) {

            throw new CadastroDuplicadoException(
                    "Já existe uma conta com esse nome no contexto informado.");
        }

        return repository.saveAndFlush(conta);
    }


    @Transactional
    public ContaFinanceira atualizar(
            Long id,
            String nome,
            TipoConta tipo) {

        ContaFinanceira conta = buscarPorId(id);

        String nomeNormalizado =
                nome == null ? null : nome.strip();

        if (repository.existsByNomeIgnoreCaseAndContextoAndIdNot(
                nomeNormalizado,
                conta.getContexto(),
                id)) {

            throw new CadastroDuplicadoException(
                    "Já existe outra conta com esse nome no mesmo contexto.");
        }

        conta.atualizar(nome, tipo);

        return repository.saveAndFlush(conta);
    }


    @Transactional
    public ContaFinanceira ativar(Long id) {

        ContaFinanceira conta = buscarPorId(id);

        conta.ativar();

        return repository.saveAndFlush(conta);
    }

    @Transactional
    public ContaFinanceira inativar(Long id) {

        ContaFinanceira conta = buscarPorId(id);

        conta.inativar();

        return repository.saveAndFlush(conta);
    }
}
