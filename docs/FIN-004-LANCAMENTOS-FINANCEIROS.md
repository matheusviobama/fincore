# FIN-004 — Receitas e despesas

As telas compartilham um componente Angular e a API `/api/v1/lancamentos`. A aplicação usa os serviços de contas e categorias da FIN-003 para obter os cadastros. O lançamento exige conta ativa do mesmo contexto e categoria ativa do tipo correspondente. Categorias são compartilhadas entre PF e PJ. A competência obrigatória da FIN-002 é informada no formulário. O vencimento é opcional e os registros sem esta data aparecem na consulta sem filtro mensal.

A migration V5 adiciona uma conta prevista opcional no esquema para preservar registros da V3/V4. A API exige conta para cadastros novos e atualizações. Um lançamento pendente anterior à V5 pode ser editado para receber uma conta antes da liquidação. A consulta de registros legados liquidados apresenta a conta registrada na liquidação.

## API

| Método e caminho | Resultado |
| --- | --- |
| POST `/api/v1/lancamentos` | 201 com lançamento pendente e cabeçalho `Location` |
| GET `/api/v1/lancamentos/{id}` | 200 com lançamento e dados de liquidação, quando existentes |
| GET `/api/v1/lancamentos` | 200 com `registros`, `previsto`, `liquidado` e `pendente` |
| PUT `/api/v1/lancamentos/{id}` | 200 com lançamento pendente atualizado. O tipo é preservado. |
| PATCH `/api/v1/lancamentos/{id}/cancelar` | 200 com status `CANCELADO` |
| POST `/api/v1/lancamentos/{id}/liquidar` | 200 com status `LIQUIDADO`, valor e data efetivos |

O cadastro recebe `tipo`, `descricao`, `contexto`, `categoriaId`, `contaId`, `valorPrevisto`, `dataCompetencia` e `dataVencimento`. A liquidação usa `valor` e `dataLiquidacao`. Envie datas no formato AAAA-MM-DD e valores positivos como strings decimais com até 17 dígitos inteiros e duas casas decimais.

A listagem aceita filtros opcionais combináveis por `tipo`, `contexto`, `categoriaId`, `contaId`, `status`, `descricao`, `inicio` e `fim`. Os limites de vencimento são inclusivos. A pesquisa encontra trechos da descrição sem distinguir maiúsculas de minúsculas.

Os indicadores das telas usam o conjunto filtrado por vencimento. Previsto soma o valor previsto dos lançamentos pendentes e liquidados. Pendente soma o previsto dos pendentes. Liquidado soma o valor efetivo dos liquidados. Todos os indicadores partem de zero e são calculados em `BigDecimal`. A data efetiva fica disponível para os relatórios futuros.

A liquidação encerra integralmente a obrigação em uma única operação, inclusive quando o valor efetivo difere do previsto. Atualização, cancelamento e liquidação bloqueiam o lançamento até o fim da transação. A restrição de unicidade da FIN-002 também protege a liquidação. Tentativas sobre lançamentos encerrados devolvem 409 em `ProblemDetail`. O cancelamento preserva o registro.
