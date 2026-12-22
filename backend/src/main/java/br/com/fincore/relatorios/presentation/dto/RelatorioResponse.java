package br.com.fincore.relatorios.presentation.dto;

import br.com.fincore.cadastros.domain.ContextoFinanceiro;
import br.com.fincore.movimentacoes.presentation.dto.LancamentoResponse;
import br.com.fincore.relatorios.application.RelatorioFinanceiroService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record RelatorioResponse(String mes, ContextoFinanceiro contexto, LocalDate referencia, int diasProximos,
                                Mensal mensal, String transferenciasLiquidas, String fluxoCaixa, List<Saldo> saldos,
                                List<Categoria> categorias, List<Mensal> evolucao, Pendencias pendencias,
                                List<Projecao> projecoes, Empresa empresa) {
    public record Mensal(String mes, String receitasPrevistas, String receitasRecebidas, String despesasPrevistas,
                         String despesasPagas, String resultado) {
        private Mensal(RelatorioFinanceiroService.Mensal m) {
            this(m.mes().toString(), decimal(m.receitasPrevistas()), decimal(m.receitasRecebidas()),
                    decimal(m.despesasPrevistas()), decimal(m.despesasPagas()), decimal(m.resultado()));
        }
    }

    public record Saldo(Long id, String nome, ContextoFinanceiro contexto, LocalDate dataInicial, String inicial,
                        String incluindoDiaInicial, String aposDiaInicial) {
        private Saldo(RelatorioFinanceiroService.Saldo s) {
            this(s.id(), s.nome(), s.contexto(), s.dataInicial(), decimal(s.inicial()),
                    decimal(s.incluindoDiaInicial()), decimal(s.aposDiaInicial()));
        }
    }

    public record Categoria(Long id, String nome, String previsto, String pago) {
        private Categoria(RelatorioFinanceiroService.Categoria c) {
            this(c.id(), c.nome(), decimal(c.previsto()), decimal(c.pago()));
        }
    }

    public record Projecao(String mes, String aReceber, String aPagar, String faturas, String parcelas, String fluxoProjetado) {
        private Projecao(RelatorioFinanceiroService.Projecao p) {
            this(p.mes().toString(), decimal(p.aReceber()), decimal(p.aPagar()), decimal(p.faturas()),
                    decimal(p.parcelas()), decimal(p.fluxoProjetado()));
        }
    }

    public record Pendencia(LancamentoResponse lancamento, String situacao) {
        private Pendencia(RelatorioFinanceiroService.Pendencia p) {
            this(LancamentoResponse.de(p.registro()), p.situacao());
        }
    }

    public record Pendencias(String aReceber, String aPagar, int vencidas, int proximas, List<Pendencia> registros) {
        private Pendencias(RelatorioFinanceiroService.Pendencias p) {
            this(decimal(p.aReceber()), decimal(p.aPagar()), p.vencidas(), p.proximas(),
                    p.registros().stream().map(Pendencia::new).toList());
        }
    }

    public record Empresa(String faturamento, String recebido, String despesasPagas, String tributosPagos, String resultadoCaixa) {
        private Empresa(RelatorioFinanceiroService.IndicadoresPj pj) {
            this(decimal(pj.faturamento()), decimal(pj.recebido()), decimal(pj.despesasPagas()),
                    decimal(pj.tributosPagos()), decimal(pj.resultadoCaixa()));
        }
    }

    public static RelatorioResponse de(RelatorioFinanceiroService.Relatorio r) {
        return new RelatorioResponse(r.mes().toString(), r.contexto(), r.referencia(), r.diasProximos(),
                new Mensal(r.mensal()), decimal(r.transferenciasLiquidas()), decimal(r.fluxoCaixa()),
                r.saldos().stream().map(Saldo::new).toList(), r.categorias().stream().map(Categoria::new).toList(),
                r.evolucao().stream().map(Mensal::new).toList(), new Pendencias(r.pendencias()),
                r.projecoes().stream().map(Projecao::new).toList(), r.empresa() == null ? null : new Empresa(r.empresa()));
    }

    private static String decimal(BigDecimal valor) {
        return valor == null ? null : valor.toPlainString();
    }
}
