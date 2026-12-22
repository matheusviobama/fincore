package br.com.fincore.relatorios.application;

import br.com.fincore.cadastros.application.ContaFinanceiraService;
import br.com.fincore.cadastros.domain.ContaFinanceira;
import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.empresa.application.EmpresaService;
import br.com.fincore.movimentacoes.application.*;
import br.com.fincore.movimentacoes.domain.StatusLancamento;
import br.com.fincore.movimentacoes.domain.TipoLancamento;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class RelatorioFinanceiroService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final LancamentoService lancamentos;
    private final TransferenciaService transferencias;
    private final ContaFinanceiraService contas;
    private final ContasAPagarService contasAPagar;
    private final EmpresaService empresa;

    public RelatorioFinanceiroService(LancamentoService lancamentos, TransferenciaService transferencias,
                                     ContaFinanceiraService contas, ContasAPagarService contasAPagar, EmpresaService empresa) {
        this.lancamentos = lancamentos;
        this.transferencias = transferencias;
        this.contas = contas;
        this.contasAPagar = contasAPagar;
        this.empresa = empresa;
    }

    public record Mensal(YearMonth mes, BigDecimal receitasPrevistas, BigDecimal receitasRecebidas,
                         BigDecimal despesasPrevistas, BigDecimal despesasPagas) {
        public BigDecimal resultado() { return receitasRecebidas.subtract(despesasPagas); }
    }

    public record Saldo(Long id, String nome, ContextoFinanceiro contexto, LocalDate dataInicial, BigDecimal inicial,
                        BigDecimal incluindoDiaInicial, BigDecimal aposDiaInicial) {}

    public record Categoria(Long id, String nome, BigDecimal previsto, BigDecimal pago) {}

    public record Projecao(YearMonth mes, BigDecimal aReceber, BigDecimal aPagar, BigDecimal faturas, BigDecimal parcelas) {
        public BigDecimal fluxoProjetado() { return aReceber.subtract(aPagar); }
    }

    public record Pendencia(RegistroLancamento registro, String situacao) {}

    public record Pendencias(BigDecimal aReceber, BigDecimal aPagar, int vencidas, int proximas, List<Pendencia> registros) {}

    public record IndicadoresPj(BigDecimal faturamento, BigDecimal recebido, BigDecimal despesasPagas,
                                BigDecimal tributosPagos, BigDecimal resultadoCaixa) {}

    public record Relatorio(YearMonth mes, ContextoFinanceiro contexto, LocalDate referencia, int diasProximos,
                            Mensal mensal, BigDecimal transferenciasLiquidas, BigDecimal fluxoCaixa,
                            List<Saldo> saldos, List<Categoria> categorias, List<Mensal> evolucao,
                            Pendencias pendencias, List<Projecao> projecoes, IndicadoresPj empresa) {}

    public Relatorio consultar(YearMonth mes, ContextoFinanceiro contexto, LocalDate referencia, int diasProximos, boolean somenteContasAtivas) {
        if (mes.getYear() < 1 || mes.getYear() > 9998 || diasProximos < 1 || diasProximos > 365) {
            throw new IllegalArgumentException("Período ou janela de vencimento inválida.");
        }
        var inicioAno = mes.atDay(1).withDayOfYear(1);
        var fimAno = inicioAno.plusYears(1).minusDays(1);
        var fimMes = mes.atEndOfMonth();
        var saldos = new LinkedHashMap<Long, SaldoAcumulado>();
        var inicioLeitura = inicioAno;
        for (var conta : contas.listar(contexto, null)) {
            saldos.put(conta.getId(), new SaldoAcumulado(conta));
            if (conta.getDataSaldoInicial().isBefore(inicioLeitura)) {
                inicioLeitura = conta.getDataSaldoInicial();
            }
        }
        var meses = new TreeMap<YearMonth, Totais>();
        var categorias = new LinkedHashMap<Long, TotaisCategoria>();
        var fluxoTransferencias = ZERO;
        var faturamento = ZERO;
        var pj = new Totais();
        for (int numero = 1; numero <= 12; numero++) {
            meses.put(YearMonth.of(mes.getYear(), numero), new Totais());
        }

        for (var registro : lancamentos.consultarPeriodo(contexto, inicioLeitura, fimAno)) {
            if (registro.status() == StatusLancamento.CANCELADO) continue;
            boolean receita = registro.tipo() == TipoLancamento.RECEITA;
            var vencimento = registro.dataVencimento();
            if (vencimento != null) {
                var competenciaPrevista = YearMonth.from(vencimento);
                var total = meses.get(competenciaPrevista);
                if (total != null) total.adicionarPrevisto(receita, registro.valorPrevisto());
                if (!receita && competenciaPrevista.equals(mes)) {
                    categoria(categorias, registro).adicionarPrevisto(registro.valorPrevisto());
                }
            }
            if (receita && registro.contexto() == ContextoFinanceiro.PJ && YearMonth.from(registro.dataCompetencia()).equals(mes)) {
                faturamento = faturamento.add(registro.valorPrevisto());
            }
            if (registro.valorLiquidado() != null && registro.dataLiquidacao() != null) {
                var efetiva = registro.dataLiquidacao();
                var periodo = YearMonth.from(efetiva);
                var valor = registro.valorLiquidado();
                var total = meses.get(periodo);
                if (total != null) total.adicionarRealizado(receita, valor);
                if (periodo.equals(mes)) {
                    if (!receita) categoria(categorias, registro).adicionarPago(valor);
                    if (registro.contexto() == ContextoFinanceiro.PJ) pj.adicionarRealizado(receita, valor);
                }
                var saldo = saldos.get(registro.contaId());
                if (saldo != null && !efetiva.isAfter(fimMes)) saldo.movimentar(efetiva, receita ? valor : valor.negate());
            }
        }

        for (var transferencia : transferencias.listar(null, null, inicioLeitura, fimMes)) {
            var origem = saldos.get(transferencia.origem().id());
            var destino = saldos.get(transferencia.destino().id());
            var valor = transferencia.valor();
            var data = transferencia.data();
            if (origem != null) origem.movimentar(data, valor.negate());
            if (destino != null) destino.movimentar(data, valor);
            if (contexto != null && YearMonth.from(data).equals(mes) && (origem == null) != (destino == null)) {
                fluxoTransferencias = fluxoTransferencias.add(destino != null ? valor : valor.negate());
            }
        }

        var mensal = meses.get(mes).mensal(mes);
        var pendentes = lancamentos.consultarPendentes(contexto);
        var empresaNoPeriodo = contexto == ContextoFinanceiro.PF ? null : new IndicadoresPj(faturamento,
                pj.recebido, pj.pago, empresa.tributosPagos(mes.atDay(1), fimMes), pj.recebido.subtract(pj.pago));
        return new Relatorio(mes, contexto, referencia, diasProximos, mensal, fluxoTransferencias,
                mensal.resultado().add(fluxoTransferencias), saldos.values().stream()
                .filter(s -> !somenteContasAtivas || s.conta.isAtivo())
                .map(s -> s.saldo(fimMes))
                .toList(),
                categorias.values().stream().map(TotaisCategoria::registro)
                        .sorted(Comparator.comparing(Categoria::pago).reversed().thenComparing(Categoria::nome)).toList(),
                meses.entrySet().stream().map(e -> e.getValue().mensal(e.getKey())).toList(),
                pendencias(pendentes, referencia, diasProximos), projetar(mes, contexto, pendentes), empresaNoPeriodo);
    }

    private TotaisCategoria categoria(Map<Long, TotaisCategoria> categorias, RegistroLancamento registro) {
        return categorias.computeIfAbsent(registro.categoriaId(), id -> new TotaisCategoria(id, registro.categoria()));
    }

    private Pendencias pendencias(List<RegistroLancamento> registros, LocalDate referencia, int dias) {
        BigDecimal receber = ZERO;
        BigDecimal pagar = ZERO;
        int vencidas = 0;
        int proximas = 0;
        var detalhes = new ArrayList<Pendencia>();
        var limite = referencia.plusDays(dias);
        for (var registro : registros) {
            if (registro.tipo() == TipoLancamento.RECEITA) receber = receber.add(registro.valorPrevisto());
            else pagar = pagar.add(registro.valorPrevisto());
            var data = registro.dataVencimento();
            String situacao = "SEM_VENCIMENTO";
            if (data != null) {
                if (data.isBefore(referencia)) {
                    vencidas++;
                    situacao = "VENCIDA";
                } else if (!data.isAfter(limite)) {
                    proximas++;
                    situacao = "PROXIMA";
                } else {
                    situacao = "FUTURA";
                }
            }
            detalhes.add(new Pendencia(registro, situacao));
        }
        return new Pendencias(receber, pagar, vencidas, proximas, List.copyOf(detalhes));
    }

    private List<Projecao> projetar(YearMonth mes, ContextoFinanceiro contexto, List<RegistroLancamento> pendentes) {
        var meses = new TreeMap<YearMonth, TotaisProjetados>();
        for (int deslocamento = 1; deslocamento <= 12; deslocamento++) {
            meses.put(mes.plusMonths(deslocamento), new TotaisProjetados());
        }
        for (var pendente : pendentes) {
            if (pendente.dataVencimento() == null) continue;
            var total = meses.get(YearMonth.from(pendente.dataVencimento()));
            if (total == null) continue;
            total.adicionar(pendente);
        }
        for (var obrigacao : contasAPagar.listarObrigacoes(contexto, StatusLancamento.PENDENTE)) {
            var registro = obrigacao.lancamento();
            var total = meses.get(YearMonth.from(registro.dataVencimento()));
            if (total != null) total.destacarObrigacao(obrigacao);
        }
        return meses.entrySet().stream().map(e -> e.getValue().projecao(e.getKey())).toList();
    }

    private static final class Totais {
        private BigDecimal previstoReceita = ZERO;
        private BigDecimal previstoDespesa = ZERO;
        private BigDecimal recebido = ZERO;
        private BigDecimal pago = ZERO;

        private void adicionarPrevisto(boolean receita, BigDecimal valor) {
            if (receita) previstoReceita = previstoReceita.add(valor);
            else previstoDespesa = previstoDespesa.add(valor);
        }

        private void adicionarRealizado(boolean receita, BigDecimal valor) {
            if (receita) recebido = recebido.add(valor);
            else pago = pago.add(valor);
        }

        private Mensal mensal(YearMonth mes) {
            return new Mensal(mes, previstoReceita, recebido, previstoDespesa, pago);
        }
    }

    private static final class TotaisCategoria {
        private final Long id;
        private final String nome;
        private BigDecimal previsto = ZERO;
        private BigDecimal pago = ZERO;

        private TotaisCategoria(Long id, String nome) {
            this.id = id;
            this.nome = nome;
        }

        private void adicionarPrevisto(BigDecimal valor) { previsto = previsto.add(valor); }

        private void adicionarPago(BigDecimal valor) { pago = pago.add(valor); }

        private Categoria registro() { return new Categoria(id, nome, previsto, pago); }
    }

    private static final class TotaisProjetados {
        private BigDecimal aReceber = ZERO;
        private BigDecimal aPagar = ZERO;
        private BigDecimal faturas = ZERO;
        private BigDecimal parcelas = ZERO;

        private void adicionar(RegistroLancamento registro) {
            if (registro.tipo() == TipoLancamento.RECEITA) aReceber = aReceber.add(registro.valorPrevisto());
            else aPagar = aPagar.add(registro.valorPrevisto());
        }

        private void destacarObrigacao(ContasAPagarService.Obrigacao registro) {
            var valor = registro.lancamento().valorPrevisto();
            if (registro.cartaoId() != null) faturas = faturas.add(valor);
            else parcelas = parcelas.add(valor);
        }

        private Projecao projecao(YearMonth mes) { return new Projecao(mes, aReceber, aPagar, faturas, parcelas); }
    }

    private static final class SaldoAcumulado {
        private final ContaFinanceira conta;
        private BigDecimal naDataInicial = ZERO;
        private BigDecimal depoisDaDataInicial = ZERO;

        private SaldoAcumulado(ContaFinanceira conta) { this.conta = conta; }

        private void movimentar(LocalDate data, BigDecimal valor) {
            if (data.equals(conta.getDataSaldoInicial())) naDataInicial = naDataInicial.add(valor);
            else if (data.isAfter(conta.getDataSaldoInicial())) depoisDaDataInicial = depoisDaDataInicial.add(valor);
        }

        private Saldo saldo(LocalDate fimMes) {
            var inicial = conta.getSaldoInicial();
            boolean aberto = !conta.getDataSaldoInicial().isAfter(fimMes);
            var aposAbertura = aberto ? inicial.add(depoisDaDataInicial) : null;
            return new Saldo(conta.getId(), conta.getNome(), conta.getContexto(), conta.getDataSaldoInicial(), inicial,
                    aberto ? aposAbertura.add(naDataInicial) : null, aposAbertura);
        }
    }
}
