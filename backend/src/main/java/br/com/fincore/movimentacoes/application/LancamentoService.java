package br.com.fincore.movimentacoes.application;

import br.com.fincore.cadastros.application.CadastroNaoEncontradoException;
import br.com.fincore.cadastros.application.CategoriaService;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.*;
import br.com.fincore.movimentacoes.infrastructure.LancamentoFinanceiroRepository;
import br.com.fincore.movimentacoes.infrastructure.LiquidacaoFinanceiraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LancamentoService {
    private final LancamentoFinanceiroRepository lancamentos;
    private final LiquidacaoFinanceiraRepository liquidacoes;
    private final CategoriaService categorias;
    private final ContaFinanceiraService contas;

    public LancamentoService(LancamentoFinanceiroRepository lancamentos, LiquidacaoFinanceiraRepository liquidacoes,
                             CategoriaService categorias, ContaFinanceiraService contas) {
        this.lancamentos = lancamentos;
        this.liquidacoes = liquidacoes;
        this.categorias = categorias;
        this.contas = contas;
    }

    public record Dados(String descricao, ContextoFinanceiro contexto, Long categoriaId, Long contaId,
                        BigDecimal valorPrevisto, LocalDate dataCompetencia, LocalDate dataVencimento) {}

    public List<RegistroLancamento> consultarPeriodo(ContextoFinanceiro contexto, LocalDate inicio, LocalDate fim) {
        return lancamentos.consultarPeriodo(contexto, inicio, fim);
    }

    public List<RegistroLancamento> consultarPendentes(ContextoFinanceiro contexto) {
        return lancamentos.consultarPendentes(contexto);
    }

    public List<RegistroLancamento> buscarRegistros(List<Long> ids) {
        return ids.isEmpty() ? List.of() : lancamentos.buscarRegistros(ids);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public LancamentoFinanceiro criarDespesaGerenciada(Dados dados) {
        var categoria = categorias.buscarPorId(dados.categoriaId());
        var conta = contas.bloquearPorId(dados.contaId());
        return lancamentos.save(LancamentoFinanceiro.despesaGerenciada(categoria, conta, dados.descricao(),
                dados.contexto(), dados.valorPrevisto(), dados.dataCompetencia(), dados.dataVencimento()));
    }

    public RegistroLancamento buscar(Long id) {
        return lancamentos.buscarRegistro(id).orElseThrow(this::naoEncontrado);
    }

    public ResumoLancamentos listar(TipoLancamento tipo, ContextoFinanceiro contexto, Long categoriaId,
                                          Long contaId, StatusLancamento status, LocalDate inicio,
                                          LocalDate fim, String descricao) {
        if (inicio != null && fim != null && inicio.isAfter(fim)) {
            throw new IllegalArgumentException("O início do período deve anteceder o fim.");
        }
        return ResumoLancamentos.de(lancamentos.filtrar(tipo, contexto, categoriaId, contaId, status, inicio, fim,
                descricao == null || descricao.isBlank() ? null : descricao.strip()));
    }

    @Transactional
    public RegistroLancamento criar(TipoLancamento tipo, Dados dados) {
        var categoria = categorias.buscarPorId(dados.categoriaId());
        var conta = contas.buscarPorId(dados.contaId());
        var lancamento = new LancamentoFinanceiro(categoria, conta, dados.descricao(), dados.contexto(),
                tipo, dados.valorPrevisto(), dados.dataCompetencia(), dados.dataVencimento());
        return new RegistroLancamento(lancamentos.save(lancamento), null);
    }

    @Transactional
    public RegistroLancamento atualizar(Long id, Dados dados) {
        var lancamento = bloquearPendente(id);
        validarEdicaoDireta(lancamento);
        var categoria = categorias.buscarPorId(dados.categoriaId());
        var conta = contas.buscarPorId(dados.contaId());
        lancamento.atualizar(categoria, conta, dados.descricao(), dados.contexto(),
                dados.valorPrevisto(), dados.dataCompetencia(), dados.dataVencimento());
        return new RegistroLancamento(lancamento, null);
    }

    @Transactional
    public RegistroLancamento cancelar(Long id) {
        var lancamento = bloquearPendente(id);
        validarEdicaoDireta(lancamento);
        lancamento.cancelar();
        return new RegistroLancamento(lancamento, null);
    }

    @Transactional
    public RegistroLancamento liquidar(Long id, BigDecimal valor, LocalDate data) {
        var lancamento = bloquearPendente(id);
        if (lancamento.getConta() == null) {
            throw new IllegalArgumentException("Associe uma conta ao lançamento antes de liquidá-lo.");
        }
        var liquidacao = new LiquidacaoFinanceira(lancamento, lancamento.getConta(), valor, data, null);
        return new RegistroLancamento(lancamento, liquidacoes.save(liquidacao));
    }

    private void validarEdicaoDireta(LancamentoFinanceiro lancamento) {
        if (lancamento.isObrigacaoGerenciada()) {
            throw new LancamentoGerenciadoException();
        }
    }

    private LancamentoFinanceiro bloquearPendente(Long id) {
        var lancamento = lancamentos.bloquearPorId(id).orElseThrow(this::naoEncontrado);
        if (lancamento.getStatus() != StatusLancamento.PENDENTE) {
            throw new LancamentoNaoPendenteException();
        }
        return lancamento;
    }

    private CadastroNaoEncontradoException naoEncontrado() {
        return new CadastroNaoEncontradoException("Lançamento financeiro não encontrado.");
    }
}
