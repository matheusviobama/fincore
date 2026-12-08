package br.com.fincore.movimentacoes.application;

import br.com.fincore.cadastros.application.CadastroDuplicadoException;
import br.com.fincore.cadastros.application.CadastroNaoEncontradoException;
import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.domain.CartaoCredito;
import br.com.fincore.movimentacoes.domain.Financiamento;
import br.com.fincore.movimentacoes.domain.ObrigacaoFinanceira;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.infrastructure.CartaoCreditoRepository;
import br.com.fincore.movimentacoes.infrastructure.FinanciamentoRepository;
import br.com.fincore.movimentacoes.infrastructure.ObrigacaoFinanceiraRepository;
import br.com.fincore.shared.domain.ValorMonetario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ContasAPagarService {
    private final CartaoCreditoRepository cartoes;
    private final FinanciamentoRepository financiamentos;
    private final ObrigacaoFinanceiraRepository obrigacoes;
    private final LancamentoService lancamentos;
    private final ContaFinanceiraService contas;

    public ContasAPagarService(CartaoCreditoRepository cartoes, FinanciamentoRepository financiamentos,
                             ObrigacaoFinanceiraRepository obrigacoes, LancamentoService lancamentos,
                             ContaFinanceiraService contas) {
        this.cartoes = cartoes;
        this.financiamentos = financiamentos;
        this.obrigacoes = obrigacoes;
        this.lancamentos = lancamentos;
        this.contas = contas;
    }

    public record Cartao(Long id, String identificacao, ContextoFinanceiro contexto, boolean ativo) {
        private Cartao(CartaoCredito cartao) {
            this(cartao.getId(), cartao.getIdentificacao(), cartao.getContexto(), cartao.isAtivo());
        }
    }

    public record Obrigacao(Long id, Long cartaoId, YearMonth referencia, Long financiamentoId, Integer numeroParcela,
                           RegistroLancamento lancamento) {}

    public record DadosFinanciamento(String descricao, ContextoFinanceiro contexto, BigDecimal valorParcela,
                                     Long categoriaId, Long contaId, int quantidadeParcelas,
                                     LocalDate proximoVencimento, List<LocalDate> demaisVencimentos) {}

    public record Contrato(Long id, String descricao, ContextoFinanceiro contexto, BigDecimal valorParcela,
                           long parcelasRestantes, LocalDate proximoVencimento, List<Obrigacao> parcelas) {}

    public record CadastroFinanciamento(Contrato contrato, boolean criado) {}

    public record Projecao(YearMonth mes, ContextoFinanceiro contexto, BigDecimal valor) {}

    public List<Cartao> listarCartoes() {
        return cartoes.findAllByOrderByIdentificacaoAscIdAsc().stream().map(Cartao::new).toList();
    }

    @Transactional
    public Cartao criarCartao(String identificacao, ContextoFinanceiro contexto) {
        return new Cartao(cartoes.save(new CartaoCredito(identificacao, contexto)));
    }

    @Transactional
    public Cartao alterarStatusCartao(Long id, boolean ativo) {
        var cartao = bloquearCartao(id);
        cartao.alterarStatus(ativo);
        return new Cartao(cartao);
    }

    @Transactional
    public Obrigacao criarFatura(Long cartaoId, YearMonth referencia, LocalDate vencimento,
                                 Long categoriaId, Long contaId, BigDecimal valor) {
        var cartao = bloquearCartao(cartaoId);
        if (!cartao.isAtivo()) {
            throw new IllegalArgumentException("O cartão está inativo.");
        }
        if (obrigacoes.existsByCartaoIdAndMesReferencia(cartaoId, referencia.atDay(1))) {
            throw new CadastroDuplicadoException("Já existe uma fatura para este cartão no mês informado.");
        }

        var dados = new LancamentoService.Dados("Fatura " + cartao.getIdentificacao() + " • " + referencia,
                cartao.getContexto(), categoriaId, contaId, valor, referencia.atDay(1), vencimento);
        var despesa = lancamentos.criarDespesaGerenciada(dados);
        var fatura = obrigacoes.save(ObrigacaoFinanceira.fatura(cartao, referencia, despesa));
        return registrar(fatura, new RegistroLancamento(despesa, null));
    }

    public List<Obrigacao> listarObrigacoes(ContextoFinanceiro contexto, StatusLancamento status) {
        return registrarLista(obrigacoes.listar(contexto, status, null));
    }

    @Transactional
    public CadastroFinanciamento criarFinanciamento(UUID chave, DadosFinanciamento dados) {
        var vencimentos = Financiamento.validarVencimentos(dados.quantidadeParcelas(), dados.proximoVencimento(), dados.demaisVencimentos());
        var valor = ValorMonetario.positivo(dados.valorParcela());
        var descricao = dados.descricao().strip();

        var existente = financiamentos.findByChaveOperacao(chave);
        if (existente.isPresent()) {
            return repetirFinanciamento(existente.get(), dados, descricao, valor, vencimentos);
        }
        // Serializa reenvios entre transações para a mesma conta.
        contas.bloquearPorId(dados.contaId());
        existente = financiamentos.findByChaveOperacao(chave);
        if (existente.isPresent()) {
            return repetirFinanciamento(existente.get(), dados, descricao, valor, vencimentos);
        }

        var financiamento = financiamentos.save(new Financiamento(descricao, chave));
        var parcelas = new ArrayList<Obrigacao>();
        for (int indice = 0; indice < vencimentos.size(); indice++) {
            int numero = indice + 1;
            var vencimento = vencimentos.get(indice);
            var despesa = lancamentos.criarDespesaGerenciada(new LancamentoService.Dados(
                    descricao + " • Parcela " + numero, dados.contexto(), dados.categoriaId(), dados.contaId(),
                    valor, vencimento, vencimento));
            var parcela = obrigacoes.save(ObrigacaoFinanceira.parcela(financiamento, numero, despesa));
            parcelas.add(registrar(parcela, new RegistroLancamento(despesa, null)));
        }
        return new CadastroFinanciamento(contrato(financiamento, List.copyOf(parcelas)), true);
    }

    public Contrato buscarFinanciamento(Long id) {
        var financiamento = financiamentos.findById(id)
                .orElseThrow(() -> new CadastroNaoEncontradoException("Financiamento não encontrado."));
        return contrato(financiamento, registrarLista(obrigacoes.listar(null, null, id)));
    }

    public List<Projecao> projetar(LocalDate inicio, ContextoFinanceiro contexto) {
        record Grupo(YearMonth mes, ContextoFinanceiro contexto) {}
        Map<Grupo, BigDecimal> totais = new TreeMap<>(Comparator.comparing(Grupo::mes).thenComparing(Grupo::contexto));
        for (var obrigacao : obrigacoes.listar(contexto, StatusLancamento.PENDENTE, null)) {
            var despesa = obrigacao.getLancamento();
            if (obrigacao.getFinanciamento() != null && !despesa.getDataVencimento().isBefore(inicio)) {
                var grupo = new Grupo(YearMonth.from(despesa.getDataVencimento()), despesa.getContexto());
                totais.merge(grupo, despesa.getValorPrevisto(), BigDecimal::add);
            }
        }
        return totais.entrySet().stream()
                .map(total -> new Projecao(total.getKey().mes(), total.getKey().contexto(), total.getValue())).toList();
    }

    private CadastroFinanciamento repetirFinanciamento(Financiamento financiamento, DadosFinanciamento dados,
                                                        String descricao, BigDecimal valor, List<LocalDate> vencimentos) {
        var parcelas = registrarLista(obrigacoes.listar(null, null, financiamento.getId()));
        var primeira = parcelas.getFirst().lancamento();
        if (!financiamento.getDescricao().equals(descricao) || primeira.contexto() != dados.contexto()
                || !primeira.contaId().equals(dados.contaId()) || !primeira.categoriaId().equals(dados.categoriaId())
                || primeira.valorPrevisto().compareTo(valor) != 0
                || !parcelas.stream().map(parcela -> parcela.lancamento().dataVencimento()).toList().equals(vencimentos)) {
            throw new CadastroDuplicadoException("A chave da operação já foi usada com outros dados.");
        }
        return new CadastroFinanciamento(contrato(financiamento, parcelas), false);
    }

    private Contrato contrato(Financiamento financiamento, List<Obrigacao> parcelas) {
        var primeira = parcelas.getFirst().lancamento();
        var pendentes = parcelas.stream()
                .map(Obrigacao::lancamento)
                .filter(parcela -> parcela.status() == StatusLancamento.PENDENTE).toList();
        var proximo = pendentes.isEmpty() ? null : pendentes.getFirst().dataVencimento();
        return new Contrato(financiamento.getId(), financiamento.getDescricao(), primeira.contexto(),
                primeira.valorPrevisto(), pendentes.size(), proximo, parcelas);
    }

    private CartaoCredito bloquearCartao(Long id) {
        return cartoes.bloquearPorId(id)
                .orElseThrow(() -> new CadastroNaoEncontradoException("Cartão não encontrado."));
    }

    private List<Obrigacao> registrarLista(List<ObrigacaoFinanceira> entidades) {
        var ids = entidades.stream().map(entidade -> entidade.getLancamento().getId()).toList();
        var registros = lancamentos.buscarRegistros(ids).stream()
                .collect(Collectors.toMap(RegistroLancamento::id, Function.identity()));
        return entidades.stream().map(entidade -> registrar(entidade, registros.get(entidade.getLancamento().getId())))
                .toList();
    }

    private Obrigacao registrar(ObrigacaoFinanceira obrigacao, RegistroLancamento lancamento) {
        var cartao = obrigacao.getCartao();
        var financiamento = obrigacao.getFinanciamento();
        return new Obrigacao(obrigacao.getId(), cartao == null ? null : cartao.getId(),
                cartao == null ? null : YearMonth.from(obrigacao.getMesReferencia()),
                financiamento == null ? null : financiamento.getId(), obrigacao.getNumeroParcela(), lancamento);
    }
}
