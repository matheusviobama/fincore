# FIN-003 — Cadastros financeiros

## Escopo e arquitetura

A FIN-003 disponibiliza cadastro, listagem, consulta individual, edição, ativação e inativação de contas financeiras e categorias. A [FIN-002](FIN-002-MODELAGEM-FINANCEIRA.md) descreve a modelagem sobre a qual a API opera.

- **Application**. `ContaFinanceiraService` e `CategoriaService` coordenam filtros, buscas, duplicidade e gravações. As leituras usam transações somente leitura. As escritas usam transações com `saveAndFlush`.
- **Domain**. `ContaFinanceira` e `Categoria` aplicam as regras de nome e de atualização e encapsulam o status. Novos registros nascem ativos.
- **Infrastructure**. `ContaFinanceiraRepository` e `CategoriaRepository` são repositórios Spring Data JPA. Oferecem listagens por filtros opcionais, ordenadas por nome, e buscas de duplicidade que excluem o ID em edição.
- **Presentation**. `ContaFinanceiraController` e `CategoriaController` recebem DTOs separados de criação e atualização, validam o corpo com Bean Validation e convertem as entidades em DTOs de resposta. O módulo `system.presentation` centraliza erros e encaminhamento da SPA.

## Regras e Migration V4

O nome é obrigatório e tem limite de 100 caracteres na API. O domínio retira espaços das extremidades com `strip()`, preservando a grafia armazenada. A aplicação verifica duplicidade sem distinção de maiúsculas e minúsculas. O escopo da unicidade é o contexto da conta ou o tipo da categoria e abrange registros ativos e inativos. Na edição, o próprio ID é excluído da consulta.

A migration `V4__enforce_financial_master_data_uniqueness.sql` acrescenta a coluna gerada `nome_normalizado` com `UPPER(TRIM(nome))` e as constraints `uk_conta_nome_contexto_normalizado` e `uk_categoria_nome_tipo_normalizado`. A proteção no H2 também cobre gravações concorrentes que passem pela consulta prévia. Uma base com duplicidades nos novos escopos exige tratamento dos dados antes de aplicar a V4.

A edição de contas altera nome e tipo. Contexto, saldo inicial e data de abertura do saldo são definidos na criação. A edição de categoria altera o nome e preserva o tipo. As operações de status preservam o cadastro e suas referências.

## API REST

Base `/api/v1`. Use `Content-Type: application/json` nas requisições com corpo. Os IDs são inteiros. Os dois filtros de cada lista são opcionais e combináveis. A listagem aceita `ativo=true` ou `ativo=false` e retorna `[]` quando não há resultados. As operações PATCH usam corpo vazio.

| Método e endpoint | Exemplo de requisição ou parâmetros | Resposta de sucesso |
| --- | --- | --- |
| GET `/contas` | `/contas?contexto=PF&ativo=true`, contexto `PF` ou `PJ` | 200, lista de contas |
| GET `/contas/{id}` | `/contas/1` | 200, objeto conta |
| POST `/contas` | `{"nome":"Conta sintética","contexto":"PF","tipo":"POUPANCA","saldoInicial":"1250.90","dataSaldoInicial":"2026-12-03"}` | 201, objeto conta e `Location: /api/v1/contas/1` |
| PUT `/contas/{id}` | `/contas/1`, `{"nome":"Conta revisada","tipo":"CARTEIRA"}` | 200, objeto conta atualizado |
| PATCH `/contas/{id}/ativar` | `/contas/1/ativar` | 200, objeto conta com `"ativo":true` |
| PATCH `/contas/{id}/inativar` | `/contas/1/inativar` | 200, objeto conta com `"ativo":false` |
| GET `/categorias` | `/categorias?tipo=DESPESA&ativo=true`, tipo `RECEITA` ou `DESPESA` | 200, lista de categorias |
| GET `/categorias/{id}` | `/categorias/2` | 200, objeto categoria |
| POST `/categorias` | `{"nome":"Despesa sintética","tipo":"DESPESA"}` | 201, objeto categoria e `Location: /api/v1/categorias/2` |
| PUT `/categorias/{id}` | `/categorias/2`, `{"nome":"Despesa revisada"}` | 200, objeto categoria atualizado |
| PATCH `/categorias/{id}/ativar` | `/categorias/2/ativar` | 200, objeto categoria com `"ativo":true` |
| PATCH `/categorias/{id}/inativar` | `/categorias/2/inativar` | 200, objeto categoria com `"ativo":false` |

Exemplos sintéticos dos objetos de resposta. As listagens devolvem arrays desses mesmos objetos.

```json
{
  "id": 1,
  "nome": "Conta sintética",
  "contexto": "PF",
  "tipo": "POUPANCA",
  "saldoInicial": "1250.90",
  "dataSaldoInicial": "2026-12-03",
  "ativo": true,
  "criadoEm": "2026-12-03T09:00:00",
  "atualizadoEm": null
}
```

```json
{
  "id": 2,
  "nome": "Despesa sintética",
  "tipo": "DESPESA",
  "ativo": true,
  "criadoEm": "2026-12-03T09:00:00",
  "atualizadoEm": null
}
```

Os tipos de conta são `CONTA_CORRENTE`, `POUPANCA`, `CONTA_PAGAMENTO`, `INVESTIMENTO`, `CARTEIRA` e `OUTROS`. A data usa `AAAA-MM-DD`. O saldo inicial trafega como string decimal com sinal negativo opcional, até 17 dígitos inteiros e até duas casas decimais separadas por ponto. O controller constrói o `BigDecimal` a partir do texto, e a resposta usa `toPlainString()`.

## Erros HTTP

`ApiExceptionHandler` usa `@Order(-1)` para que o tratamento da aplicação tenha precedência sobre o tratamento padrão de Problem Details do Spring Boot. A resposta usa `ProblemDetail`, com `detail` para a mensagem e, quando definido, `codigo`. A validação de DTOs inclui `erros`, um mapa de campo para mensagem.

| HTTP | Código e condição |
| --- | --- |
| 400 | `ERRO_VALIDACAO` para falhas de validação do DTO e `DADOS_INVALIDOS` para argumentos rejeitados no domínio. Falhas de leitura ou conversão tratadas pelo Spring podem retornar 400 com detalhe genérico. |
| 404 | `CADASTRO_NAO_ENCONTRADO` para ID inexistente. Caminhos REST inexistentes mantêm HTTP 404. |
| 409 | `CADASTRO_DUPLICADO` na verificação da aplicação e `REGISTRO_DUPLICADO` na violação de unicidade no banco (SQLState `23505`). |
| 500 | `ERRO_INTERNO` para falhas inesperadas com mensagem genérica. |

Exemplo de resposta 400 com `Content-Type: application/problem+json`.

```json
{
  "type": "about:blank",
  "title": "Erro de validação",
  "status": 400,
  "detail": "Verifique os campos informados.",
  "instance": "/api/v1/categorias",
  "codigo": "ERRO_VALIDACAO",
  "erros": {"nome": "O nome da categoria é obrigatório."}
}
```

## Frontend e roteamento SPA

Angular 21, PrimeNG 21, TypeScript e Reactive Forms compõem a tela standalone `Cadastros`, carregada pelas rotas `/contas` e `/categorias`. `cadastros.models.ts` define os contratos e `ContasApi` e `CategoriasApi` acessam a API real via `HttpClient`.

As telas mostram totais de contas, contas PF e PJ e categorias de receita e despesa. Indicadores usam o conjunto completo. A pesquisa por nome ignora acentos e caixa e combina localmente contexto ou tipo com status. Os modais validam os campos, bloqueiam os campos imutáveis e apresentam mensagens de servidor no campo correspondente. Há confirmação para alteração de status, estados de carregamento e lista vazia e feedback de sucesso ou erro. A formatação em BRL opera sobre a string do saldo e preserva todos os dígitos. O tema Aura acompanha a preferência clara ou escura do FinCore.

Durante a implementação, o mapeamento divergente do backend provocava HTTP 404 ao recarregar `/contas`. O `SpaController` agora encaminha `/contas`, `/categorias` e as outras sete rotas de página conhecidas para `forward:/index.html`. `SpaControllerTest` verifica os nove encaminhamentos e o 404 de um endpoint REST inexistente.

## Ambientes e execução

| Perfil | Persistência e uso |
| --- | --- |
| DEV | Banco H2 em arquivo em `%LOCALAPPDATA%\FinCore\dev` por padrão, com console H2 limitado ao loopback. Os scripts `Start-Backend.ps1` e `Start-Frontend.ps1` iniciam backend e Angular. O proxy Angular encaminha `/api/**` para a porta 8080. |
| TEST | H2 em memória por padrão, com console desabilitado. O teste de persistência em arquivo usa uma base temporária. |
| LOCAL | Perfil padrão do JAR, com H2 em arquivo em `%LOCALAPPDATA%\FinCore` e console desabilitado. `FINCORE_DATA_DIR` e `FINCORE_PORT` permitem configurar diretório e porta. |

Na raiz, execute `./scripts/Build-Integrated.ps1` em PowerShell. O script instala a partir do lockfile, compila o Angular e executa `clean verify` no perfil Maven `integrated`, empacotando a SPA em `backend/target/fincore.jar`. Inicie com `./scripts/Start-Application.ps1` ou `java -jar backend/target/fincore.jar` usando JDK 21 e acesse `http://127.0.0.1:8080`.

## Aceite e validações

- Os controllers são cobertos com MockMvc para gravação, consulta, filtros, status e erros 400, 404 e 409. A persistência cobre a unicidade normalizada e os escopos distintos.
- O frontend usa Vitest para o estado do dashboard e, nos cadastros, para precisão decimal, busca e edição com resposta de duplicidade.
- A revisão final executou 58 testes de backend com sucesso, incluindo 13 em `ContaFinanceiraControllerTest`, 13 em `CategoriaControllerTest` e 10 em `SpaControllerTest`. Os 5 testes do frontend passaram.
- O build Angular e o build integrado concluíram com sucesso. O Maven empacotou `backend/target/fincore.jar` e executou novamente os 58 testes durante o `verify`. O npm reportou 10 alertas moderados e 1 alto na auditoria da instalação. O Flyway emitiu um aviso sobre a versão H2 2.5.252 e validou as quatro migrations.
- O desenvolvedor relatou validação manual das funcionalidades e da execução integrada. Para reproduzir, use dados sintéticos, cadastre e edite os dois tipos de registro, confira filtros, duplicidade e alternância de status e recarregue `/contas` e `/categorias` no JAR.
- As listas carregam o conjunto completo e a API oferece filtros opcionais, sem paginação. O fluxo de movimentações permanece no roadmap.
