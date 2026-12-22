package br.com.fincore.relatorios.presentation;

import br.com.fincore.relatorios.presentation.dto.RelatorioResponse;

public final class RelatorioCsv {
    private RelatorioCsv() {}

    public static String exportar(RelatorioResponse r) {
        var csv = new StringBuilder("\uFEFFsecao,periodo,contexto,item,indicador,valor,observacao\r\n");
        var contexto = r.contexto() == null ? "CONSOLIDADO" : r.contexto().name();
        mensal(csv, "RESUMO", contexto, r.mensal());
        linha(csv, "RESUMO", r.mes(), contexto, "", "transferencias_liquidas", r.transferenciasLiquidas(), "");
        linha(csv, "RESUMO", r.mes(), contexto, "", "fluxo_caixa", r.fluxoCaixa(), "");
        linha(csv, "PENDENCIAS", r.referencia().toString(), contexto, "", "a_receber", r.pendencias().aReceber(), "");
        linha(csv, "PENDENCIAS", r.referencia().toString(), contexto, "", "a_pagar", r.pendencias().aPagar(), "");
        linha(csv, "PENDENCIAS", r.referencia().toString(), contexto, "", "vencidas", String.valueOf(r.pendencias().vencidas()), "");
        linha(csv, "PENDENCIAS", r.referencia().toString(), contexto, "", "proximas", String.valueOf(r.pendencias().proximas()),
                r.diasProximos() + " dias");
        r.evolucao().forEach(m -> mensal(csv, "EVOLUCAO", contexto, m));
        for (var s : r.saldos()) {
            linha(csv, "SALDOS", r.mes(), s.contexto().name(), s.nome(), "abertura", s.inicial(), s.dataInicial().toString());
            linha(csv, "SALDOS", r.mes(), s.contexto().name(), s.nome(), "incluindo_dia_inicial", s.incluindoDiaInicial(), "");
            linha(csv, "SALDOS", r.mes(), s.contexto().name(), s.nome(), "apos_dia_inicial", s.aposDiaInicial(), "");
        }
        for (var c : r.categorias()) {
            linha(csv, "CATEGORIAS", r.mes(), contexto, c.nome(), "previsto", c.previsto(), "");
            linha(csv, "CATEGORIAS", r.mes(), contexto, c.nome(), "pago", c.pago(), "");
        }
        for (var p : r.pendencias().registros()) {
            var l = p.lancamento();
            linha(csv, "OBRIGACOES", l.dataVencimento() == null ? "" : l.dataVencimento().toString(),
                    l.contexto().name(), l.descricao(), l.tipo().name(), l.valorPrevisto(), p.situacao());
        }
        for (var p : r.projecoes()) {
            linha(csv, "PROJECAO", p.mes(), contexto, "", "a_receber", p.aReceber(), "");
            linha(csv, "PROJECAO", p.mes(), contexto, "", "a_pagar", p.aPagar(), "");
            linha(csv, "PROJECAO", p.mes(), contexto, "", "faturas_incluidas", p.faturas(), "");
            linha(csv, "PROJECAO", p.mes(), contexto, "", "parcelas_incluidas", p.parcelas(), "");
            linha(csv, "PROJECAO", p.mes(), contexto, "", "fluxo_projetado", p.fluxoProjetado(), "");
        }
        if (r.empresa() != null) {
            var p = r.empresa();
            linha(csv, "EMPRESA", r.mes(), "PJ", "", "faturamento", p.faturamento(), "");
            linha(csv, "EMPRESA", r.mes(), "PJ", "", "recebido", p.recebido(), "");
            linha(csv, "EMPRESA", r.mes(), "PJ", "", "despesas_pagas", p.despesasPagas(), "");
            linha(csv, "EMPRESA", r.mes(), "PJ", "", "tributos_pagos_incluidos", p.tributosPagos(), "");
            linha(csv, "EMPRESA", r.mes(), "PJ", "", "resultado_caixa", p.resultadoCaixa(), "");
        }
        return csv.toString();
    }

    private static void mensal(StringBuilder csv, String secao, String contexto, RelatorioResponse.Mensal m) {
        linha(csv, secao, m.mes(), contexto, "", "receitas_previstas", m.receitasPrevistas(), "");
        linha(csv, secao, m.mes(), contexto, "", "receitas_recebidas", m.receitasRecebidas(), "");
        linha(csv, secao, m.mes(), contexto, "", "despesas_previstas", m.despesasPrevistas(), "");
        linha(csv, secao, m.mes(), contexto, "", "despesas_pagas", m.despesasPagas(), "");
        linha(csv, secao, m.mes(), contexto, "", "resultado", m.resultado(), "");
    }

    private static void linha(StringBuilder csv, String secao, String periodo, String contexto, String item,
                              String indicador, String valor, String observacao) {
        csv.append(secao).append(',').append(periodo).append(',').append(contexto).append(',');
        String texto = item.stripLeading();
        boolean formula = !texto.isEmpty() && "=+-@".indexOf(texto.charAt(0)) >= 0
                || !item.isEmpty() && "\t\r\n".indexOf(item.charAt(0)) >= 0;
        csv.append('"').append(formula ? "'" : "").append(item.replace("\"", "\"\"")).append('"').append(',');
        csv.append(indicador).append(',').append(valor == null ? "" : valor).append(',')
                .append(observacao).append("\r\n");
    }
}
