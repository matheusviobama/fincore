# FIN-005 — Transferências financeiras

A tela **Transferências** registra e consulta movimentações entre duas contas controladas no FinCore. Origem e destino devem ser contas ativas e distintas, inclusive para movimentações entre PF e PJ. O valor é positivo, com escala de até dois decimais. A data é obrigatória e a descrição é opcional. Transferências internas ficam na tabela de transferências e preservam a separação dos totais de receitas e despesas. Saídas para contas externas seguem o fluxo de Despesas.

## API

| Método e caminho | Resposta |
| --- | --- |
| POST `/api/v1/transferencias` | 201 com `Location`, ou 200 com o registro existente ao repetir uma operação |
| GET `/api/v1/transferencias/{id}` | 200 com o registro ou 404 |
| GET `/api/v1/transferencias` | 200 com histórico por data e ID decrescentes |

O corpo do POST recebe `origemId`, `destinoId`, `valor` como string decimal, `dataTransferencia` no formato AAAA-MM-DD e `descricao` opcional. O cabeçalho `Idempotency-Key` recebe um UUID por operação lógica. Reutilizar a chave com outros dados retorna 409. Operações distintas podem ter os mesmos dados quando usam chaves diferentes. O filtro combina `origemId`, `destinoId`, `inicio` e `fim`, com datas inclusivas.

## Persistência e navegação

A migration V6 acrescenta uma chave de operação única sem alterar o histórico anterior. O serviço bloqueia as contas por ordem de ID e persiste o vínculo com as duas contas na mesma transação. A restrição de unicidade também protege a chave em solicitações concorrentes com pares de contas distintos. O formulário reutiliza a chave ao repetir um envio na mesma abertura.

A SPA registra `/transferencias` no menu. O JAR encaminha a rota para a SPA, incluindo no acesso direto e na atualização pelo navegador.
