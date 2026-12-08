package br.com.fincore.empresa.application;

import br.com.fincore.cadastros.application.CadastroDuplicadoException;
import br.com.fincore.cadastros.application.CadastroNaoEncontradoException;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.empresa.domain.*;
import br.com.fincore.empresa.infrastructure.EmpresaRepository;
import br.com.fincore.movimentacoes.application.LancamentoService;
import br.com.fincore.movimentacoes.application.RegistroLancamento;
import br.com.fincore.movimentacoes.application.TransferenciaService;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class EmpresaService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private final EmpresaRepository repository;
    private final LancamentoService lancamentos;
    private final TransferenciaService transferencias;

    public EmpresaService(EmpresaRepository repository, LancamentoService lancamentos, TransferenciaService transferencias) {
        this.repository = repository;
        this.lancamentos = lancamentos;
        this.transferencias = transferencias;
    }

    public record Registro(ObrigacaoPj obrigacao, RegistroLancamento despesa) {}

    public record Mes(BigDecimal faturamento, BigDecimal recebido, BigDecimal despesasPagas,
                      BigDecimal tributosPagos, BigDecimal resultadoCaixa, List<Registro> obrigacoes,
                      List<TransferenciaService.Registro> transferencias) {}

    public List<ParametrosTributarios> parametros() {
        return repository.parametros();
    }

    @Transactional
    public ParametrosTributarios cadastrar(ParametrosTributarios parametros) {
        return repository.adicionar(parametros);
    }

    @Transactional
    public Registro proLabore(YearMonth mes, String referencia, BigDecimal bruto) {
        if (bruto.signum() <= 0) {
            throw new IllegalArgumentException("O pró-labore bruto deve ser positivo.");
        }
        return criar(new ObrigacaoPj(null, TipoObrigacaoPj.PRO_LABORE, mes.atDay(1), referencia.strip(), null, null,
                bruto, null, null, null, null));
    }

    @Transactional
    public Registro registrarTributo(YearMonth mes, TipoObrigacaoPj tipo, String referencia) {
        if (tipo == TipoObrigacaoPj.PRO_LABORE) {
            throw new IllegalArgumentException("Use o cadastro de pró-labore para esse tipo.");
        }
        return criar(new ObrigacaoPj(null, tipo, mes.atDay(1), referencia.strip(), null, null,
                null, null, null, null, null));
    }

    @Transactional
    public Registro estimar(YearMonth mes, Long parametroId, String referencia, Long proLaboreId,
                           BigDecimal baseInformada, BigDecimal referenciaCalculo) {
        var parametro = repository.parametro(parametroId)
                .orElseThrow(() -> new CadastroNaoEncontradoException("Parâmetro tributário não encontrado."));
        var competencia = mes.atDay(1);
        BigDecimal base;
        String identificacao;
        if (parametro.tipo() == TipoObrigacaoPj.INSS) {
            if (proLaboreId == null || baseInformada != null) {
                throw new IllegalArgumentException("Selecione um pró-labore cadastrado para estimar INSS.");
            }
            var proLabore = repository.buscar(proLaboreId)
                    .orElseThrow(() -> new CadastroNaoEncontradoException("Pró-labore não encontrado."));
            if (proLabore.tipo() != TipoObrigacaoPj.PRO_LABORE || !proLabore.mes().equals(competencia)) {
                throw new IllegalArgumentException("O pró-labore deve pertencer à competência informada.");
            }
            base = proLabore.base();
            identificacao = proLabore.referencia();
        } else {
            if (proLaboreId != null || baseInformada == null || referencia == null || referencia.isBlank()) {
                throw new IllegalArgumentException("Informe atividade, receita tributável e RBT12.");
            }
            base = baseInformada;
            identificacao = referencia.strip();
        }
        var valor = parametro.estimar(competencia, base, referenciaCalculo);
        return criar(new ObrigacaoPj(null, parametro.tipo(), competencia, identificacao, parametro.id(), proLaboreId,
                base, referenciaCalculo, valor, null, null));
    }

    @Transactional
    public Registro apurar(Long id, BigDecimal valor, Long categoriaId, Long contaId, LocalDate vencimento) {
        var obrigacao = repository.bloquear(id)
                .orElseThrow(() -> new CadastroNaoEncontradoException("Obrigação não encontrada."));
        if (obrigacao.apurado() != null) {
            throw new CadastroDuplicadoException("A obrigação já tem valor confirmado.");
        }
        RegistroLancamento registro = null;
        if (valor.signum() > 0) {
            if (categoriaId == null || contaId == null || vencimento == null) {
                throw new IllegalArgumentException("Informe categoria, conta PJ e vencimento.");
            }
            if (obrigacao.tipo() == TipoObrigacaoPj.PRO_LABORE && valor.compareTo(obrigacao.base()) > 0) {
                throw new IllegalArgumentException("O pró-labore líquido não pode superar o bruto.");
            }
            var descricao = switch (obrigacao.tipo()) {
                case SIMPLES -> "Simples Nacional";
                case INSS -> "INSS sobre pró-labore";
                case PRO_LABORE -> "Pró-labore líquido";
            };
            var despesa = lancamentos.criarDespesaGerenciada(new LancamentoService.Dados(
                    descricao + " • " + obrigacao.referencia(), ContextoFinanceiro.PJ, categoriaId, contaId,
                    valor, obrigacao.mes(), vencimento));
            registro = new RegistroLancamento(despesa, null);
        }
        repository.apurar(id, valor, registro == null ? null : registro.id());
        return new Registro(repository.buscar(id).orElseThrow(), registro);
    }

    public Mes consultar(YearMonth mes) {
        var inicio = mes.atDay(1);
        var fim = mes.atEndOfMonth();
        var obrigacoes = repository.listar(inicio);
        var despesasPorId = lancamentos.buscarRegistros(obrigacoes.stream().map(ObrigacaoPj::lancamentoId)
                .filter(Objects::nonNull).toList()).stream()
                .collect(Collectors.toMap(RegistroLancamento::id, Function.identity()));
        var registros = obrigacoes.stream().map(o -> new Registro(o, despesasPorId.get(o.lancamentoId()))).toList();

        BigDecimal faturamento = ZERO;
        BigDecimal recebido = ZERO;
        BigDecimal despesas = ZERO;
        for (var movimento : lancamentos.consultarPeriodo(ContextoFinanceiro.PJ, inicio, fim)) {
            if (movimento.tipo() == TipoLancamento.RECEITA && movimento.status() != StatusLancamento.CANCELADO
                    && YearMonth.from(movimento.dataCompetencia()).equals(mes)) {
                faturamento = faturamento.add(movimento.valorPrevisto());
            }
            if (movimento.valorLiquidado() != null && YearMonth.from(movimento.dataLiquidacao()).equals(mes)) {
                if (movimento.tipo() == TipoLancamento.RECEITA) {
                    recebido = recebido.add(movimento.valorLiquidado());
                } else {
                    despesas = despesas.add(movimento.valorLiquidado());
                }
            }
        }
        // Tributos pagos no mês podem pertencer a uma competência anterior.
        var despesasTributarias = repository.tributosPagos(inicio, fim);
        var entreContextos = transferencias.listar(null, null, inicio, fim).stream()
                .filter(t -> t.origem().contexto() != t.destino().contexto()).toList();
        return new Mes(faturamento, recebido, despesas, despesasTributarias, recebido.subtract(despesas),
                registros, entreContextos);
    }

    public BigDecimal tributosPagos(LocalDate inicio, LocalDate fim) {
        return repository.tributosPagos(inicio, fim);
    }

    private Registro criar(ObrigacaoPj obrigacao) {
        return new Registro(repository.adicionar(obrigacao), null);
    }
}
