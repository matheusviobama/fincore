# FIN-002 — Modelagem financeira

## Objetivo e arquitetura

A FIN-002 estabelece o domínio e a persistência do primeiro fluxo financeiro do FinCore. O monólito Spring Boot usa JPA com Hibernate para validar o esquema H2, evoluído pelo Flyway.

- `cadastros.domain` contém contas, categorias e seus enums. `cadastros.infrastructure` contém os repositórios JPA.
- `movimentacoes.domain` contém lançamentos, liquidações, transferências e seus enums. `movimentacoes.infrastructure` contém os repositórios dessas entidades.
- `shared.domain.ValorMonetario` concentra a validação decimal. As associações de movimentações referenciam as entidades de cadastro e usam carregamento preguiçoso.

## Entidades e regras implementadas

| Entidade | Dados e invariantes |
| --- | --- |
| Conta financeira | Nome obrigatório de até 100 caracteres, contexto `PF` ou `PJ`, tipo, saldo inicial e data do saldo. O saldo inicial admite valores positivos, negativos e zero. Nasce ativa e pode ser inativada ou reativada. |
| Categoria | Nome obrigatório de até 100 caracteres, tipo `RECEITA` ou `DESPESA` e status ativo ou inativo. Uma categoria pode classificar vários lançamentos. O cadastro de categoria é compartilhado entre PF e PJ. |
| Lançamento financeiro | Representa receita ou despesa prevista e aponta para uma categoria ativa e do mesmo tipo na criação. Exige contexto PF/PJ, descrição de até 200 caracteres, valor previsto positivo e data de competência. Vencimento e observação de até 1.000 caracteres são opcionais. |
| Liquidação financeira | Registra valor realizado positivo e data em uma conta ativa do mesmo contexto do lançamento. Cada lançamento admite no máximo uma liquidação. Criar a liquidação exige status pendente e muda o lançamento para liquidado. O valor realizado é armazenado separadamente e o modelo aceita diferença em relação ao previsto. |
| Transferência | Vincula duas contas previamente persistidas, ativas e distintas, com valor positivo e data. Descrição e observação são opcionais, com limites de 200 e 1.000 caracteres. O modelo permite contas de contextos distintos. A transferência tem entidade própria e permanece fora da classificação de lançamentos por receita ou despesa. |

Os tipos de conta são `CONTA_CORRENTE`, `POUPANCA`, `CONTA_PAGAMENTO`, `INVESTIMENTO`, `CARTEIRA` e `OUTROS`. Os lançamentos nascem `PENDENTE` e podem passar para `LIQUIDADO` ou `CANCELADO`. A transição exige estado pendente. Um lançamento está vencido quando segue pendente e seu vencimento é anterior à data de referência. Vencimento é uma condição derivada.

## Precisão, esquema e consultas

`ValorMonetario` aplica escala 2 com `RoundingMode.UNNECESSARY` nas movimentações e rejeita valores que exigiriam arredondamento ou excederiam a precisão 19. `ContaFinanceira` aplica os mesmos limites na validação do saldo inicial. Os valores usam `BigDecimal` no Java e `DECIMAL(19, 2)` no H2. O saldo inicial é um dado de abertura e o previsto e o realizado têm campos próprios.

- **V2 — `V2__create_financial_master_data.sql.sql`** cria `conta_financeira` e `categoria`, com chaves primárias, índices de contexto e tipo, restrições dos enums e unicidade de categoria por nome e tipo. A [FIN-003](FIN-003-CADASTROS-FINANCEIROS.md) acrescenta a unicidade por nome normalizado.
- **V3 — `V3__create_financial_transactions.sql`** cria `lancamento_financeiro`, `liquidacao_financeira` e `transferencia`, com chaves estrangeiras para os vínculos, unicidade de liquidação por lançamento, verificações de valor positivo e de contas distintas, restrições para os enums e índices de consulta. Regras entre entidades, como compatibilidade de contexto e categoria ativa na criação, são aplicadas no domínio.

Os cinco repositórios estendem `JpaRepository`. Contas e categorias oferecem consultas por contexto e tipo, respectivamente, e verificação de existência por nome. Lançamentos podem ser consultados por contexto, tipo, status, vencimento e período de competência. Liquidações oferecem buscas por lançamento, conta e período de realização, com opções de contexto e tipo do lançamento. Transferências podem ser consultadas por origem, destino e período.

## Testes e próximos incrementos

`CadastrosPersistenceTest` e `MovimentacoesPersistenceTest` exercitam o domínio e a persistência com Spring, JPA e H2, incluindo as migrations, a separação de contextos e as regras de lançamento, liquidação e transferência.

As APIs e telas de movimentação, a orquestração transacional da liquidação, o cálculo de saldos e os relatórios são entregas futuras. Liquidação parcial, estorno, recorrência e regras de tarifas ou conciliação também permanecem para definição e implementação posteriores.
