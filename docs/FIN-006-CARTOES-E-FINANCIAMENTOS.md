# FIN-006 — Cartões de crédito e financiamentos

A rota **Contas a pagar** reúne cartões PF/PJ, faturas, parcelas e a projeção mensal. A migration V7 adiciona cartões, financiamentos e obrigações. Faturas e parcelas mantêm vínculo exclusivo com uma despesa gerenciada da FIN-004. O pagamento usa a liquidação dessa despesa. Previsto e realizado são obtidos do próprio lançamento e a despesa participa uma vez dos indicadores.

O cartão ativo permite registrar uma fatura por mês de referência. A competência representa esse mês com o dia 1 e o vencimento é informado separadamente. A fatura exige uma categoria de despesa ativa e uma conta ativa do contexto do cartão. A inativação impede novas faturas e preserva o pagamento das já registradas.

O cadastro de financiamento exige o valor fixo da parcela, o total restante, o próximo vencimento e os demais vencimentos do contrato em ordem crescente. Cada data informada representa o vencimento e a competência da parcela. O servidor grava o contrato e todas as parcelas na mesma transação. O total restante e o próximo vencimento exibidos na consulta são derivados das parcelas pendentes. A projeção soma somente parcelas pendentes a partir da data solicitada e agrupa por mês de vencimento e contexto.

Faturas e parcelas admitem quitação integral pelo fluxo da FIN-004, com data e valor efetivos informados. A despesa gerenciada preserva a origem e bloqueia edição e cancelamento no fluxo de Despesas. Uma fatura já registrada para o mesmo cartão e mês retorna 409. O financiamento requer um UUID por operação e retorna o contrato existente se houver reenvio dos mesmos dados com a mesma chave. A V7 protege as duas unicidades no banco e também a numeração por financiamento.

## API

Todos os valores monetários trafegam como strings decimais. Datas usam AAAA-MM-DD e a referência da fatura usa AAAA-MM.

| Método e rota | Contrato |
| --- | --- |
| GET `/api/v1/cartoes` | Lista cartões, com contexto e status |
| POST `/api/v1/cartoes` | Cria cartão com `identificacao` e `contexto` |
| PATCH `/api/v1/cartoes/{id}/status` | Altera o estado com `ativo` |
| POST `/api/v1/cartoes/{id}/faturas` | Registra `referencia`, `vencimento`, `valor`, `categoriaId` e `contaId` |
| GET `/api/v1/contas-a-pagar` | Lista faturas e parcelas com filtros opcionais de `contexto` e `status` |
| POST `/api/v1/financiamentos` | Cria contrato e parcelas. Recebe `descricao`, `contexto`, `valorParcela`, `categoriaId`, `contaId`, `quantidadeParcelas`, `proximoVencimento` e `demaisVencimentos`, além de `Idempotency-Key`. |
| GET `/api/v1/financiamentos/{id}` | Consulta contrato, parcelas e vencimentos |
| GET `/api/v1/financiamentos/projecao` | Projeção por mês e contexto. Requer `inicio` e aceita `contexto` opcional. |
| POST `/api/v1/lancamentos/{id}/liquidar` | Reutiliza o pagamento integral existente, com `valor` e `dataLiquidacao` |
