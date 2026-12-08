# FIN-008 — Dashboard e relatórios

Dashboard e Relatórios usam o mesmo conjunto de dados e filtros por mês, ano e contexto. O Dashboard preserva o painel de estado do sistema. Chart.js usa conversão numérica somente para desenhar os gráficos; tabelas, tooltips e CSV exibem os decimais originais.

## Critérios de cálculo

- **Previsto.** Soma os lançamentos ativos por mês de vencimento, inclusive o valor previsto de lançamentos já liquidados. Lançamentos sem vencimento continuam na lista de pendências quando abertos.
- **Realizado.** Usa a data efetiva e o valor da liquidação. O resultado mensal é a diferença entre entradas e saídas de receitas e despesas, com ponto de partida zero.
- **Fluxo de caixa.** Parte do resultado mensal e inclui o movimento líquido de transferências quando apenas um contexto é selecionado. No consolidado, as duas pernas se compensam.
- **Saldo por conta.** Soma o saldo inicial, liquidações e a perna da transferência correspondente até o fim do mês. A consulta mostra as duas leituras do dia inicial, incluindo ou excluindo as movimentações desse dia. Contas com abertura posterior ao mês ainda não têm saldo calculado.
- **Pendências atuais.** Considera os lançamentos hoje pendentes, com classificação pelo vencimento em relação à data de referência escolhida e à janela informada.
- **Projeção.** Usa vencimentos conhecidos dos 12 meses após o mês selecionado. Faturas e parcelas pendentes são subtotais do valor a pagar. Obrigações sem vencimento permanecem visíveis em pendências. A projeção não pressupõe novos lançamentos, faturas ou recorrências.
- **Indicadores PJ.** Faturamento usa a competência da receita PJ. Tributos pagos são um subtotal das saídas efetivas e o resultado de caixa usa recebimentos e despesas pagos. Estimativas preliminares de imposto permanecem na tela Empresa.

## API e CSV

`GET /api/v1/relatorios?mes=AAAA-MM` aceita `contexto=PF|PJ`, `referencia=AAAA-MM-DD` e `diasProximos` de 1 a 365. O contexto ausente é consolidado, a referência padrão é a data local e a janela padrão é 30 dias.

`GET /api/v1/relatorios/csv` aceita os mesmos filtros e retorna CSV UTF-8 com resumo, evolução, saldos, categorias, pendências, projeção e indicadores PJ. Campos de texto livre são protegidos contra interpretação como fórmulas em planilhas. Valores monetários usam strings decimais na API e são calculados com `BigDecimal` no servidor.

A feature reutiliza as rotas `/dashboard` e `/relatorios` já encaminhadas pelo Spring. O relatório usa os vínculos existentes e dispensa migration.
