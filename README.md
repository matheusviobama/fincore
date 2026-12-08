# FinCore

Aplicação financeira local para Windows, planejada para substituir uma planilha de controle pessoal e empresarial. O produto deverá centralizar lançamentos, pagamentos, saldos, relatórios e projeções, com dados persistidos no computador do usuário.

## Estado do projeto

A FIN-001 estabelece a execução local e o painel de disponibilidade do backend e do H2. A FIN-002 implementa o domínio e a persistência financeira. A FIN-003 disponibiliza contas financeiras e categorias no menu, com cadastro, edição, filtros, ativação e inativação. A FIN-004 disponibiliza receitas, despesas e liquidação integral. A FIN-005 registra transferências entre contas. A FIN-006 integra cartões e financiamentos a Contas a pagar. A FIN-007 inclui gestão PJ e estimativas tributárias, e a FIN-008 disponibiliza dashboard, relatórios e exportação CSV.

## Ferramentas e dependências

| Ferramenta | Resultado da inspeção |
| --- | --- |
| Sistema e shell | Windows NT 10.0.26300.0, PowerShell 5.1 |
| Java e javac | Oracle JDK 21.0.10 LTS, 64 bits. `JAVA_HOME` não definido na sessão |
| Node.js e npm | Node 24.13.0 e npm 11.6.2 |
| Git | 2.55.0.windows.3 |
| Maven e Angular CLI | Maven 3.9.16 via Wrapper 3.3.4 e Angular CLI 21.2.31 via npm |
| jpackage | 21.0.10, executado pelo caminho direto no JDK |
| WiX | `candle`, `light` e `wix` indisponíveis no PATH |

O backend usa Spring Boot 4.2.0, Spring Data JPA 4.2.0, Flyway 12.11.0, H2 2.5.252, JUnit Jupiter 6.1.3 e Mockito 5.24.0. O frontend usa Angular 21.2.26 (CDK 21.2.0), TypeScript 5.9.3, RxJS 7.8.2, PrimeNG Community 21.1.0, Aura 2.0.3 via `@primeuix/themes`, PrimeIcons 7.0.0 e Chart.js 4.5.1. Os testes Angular usam Vitest 4.1.12 e jsdom 28.1.0.

O PrimeNG Community e os pacotes de tema, ícones e gráficos escolhidos são MIT. A licença Community consta do `LICENSE.md` de `primeng@21.1.0`. O projeto usa a versão sem sufixo `-lts`.

## Configurar o terminal

Use um JDK 21 e o [ZIP oficial do Node para Windows x64](https://nodejs.org/dist/v24.13.0/) ou o equivalente à arquitetura do computador. Extraia o ZIP em uma pasta de sua escolha e aponte o `PATH` da sessão para essa pasta. A primeira instalação das dependências e a preparação do build podem acessar os registros públicos.

```powershell
$fincoreNode = 'C:\caminho\node-v24.13.0-win-x64'
$env:Path = "$fincoreNode;$env:Path"
node --version
npm.cmd --version
java --version
```

Se necessário, defina `JAVA_HOME` no terminal atual com o caminho do JDK 21. Os comandos funcionam com o Maven Wrapper e o Angular CLI local, independentemente da IDE.

Se a política local bloquear scripts PowerShell e sua configuração permitir, execute o script desejado em um processo com política `RemoteSigned`, por exemplo `powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\Build-Integrated.ps1`.

## Desenvolvimento

Na raiz do projeto, instale o frontend com o lockfile. Inicie backend e frontend em terminais separados.

```powershell
Push-Location frontend
npm.cmd ci
Pop-Location

.\scripts\Start-Backend.ps1
```

```powershell
.\scripts\Start-Frontend.ps1
```

Abra [FinCore em desenvolvimento](http://127.0.0.1:4200). O proxy encaminha `/api/**` para `http://127.0.0.1:8080`. Se usar outra porta no backend, ajuste também o destino em `frontend/proxy.conf.json` para desenvolvimento.

## Testes, build e execução

```powershell
.\scripts\Test-Application.ps1
.\scripts\Build-Integrated.ps1
.\scripts\Start-Application.ps1
```

O build integrado executa `npm ci`, compila a SPA e empacota `backend/target/fincore.jar` com Maven. Abra [FinCore local](http://127.0.0.1:8080). O JAR precisa apenas do Java 21 para executar. A API de estado está em `/api/v1/system/status` e o Actuator expõe `/actuator/health`.

O perfil `local` é o padrão. Seu banco fica em `%LOCALAPPDATA%\FinCore\fincore.mv.db`. O perfil `dev` usa o subdiretório `dev` e habilita o console H2 apenas em loopback. O perfil `test` usa H2 em memória, com teste adicional em arquivo temporário. Para alterar porta e diretório de dados na sessão, use `FINCORE_PORT` e `FINCORE_DATA_DIR`, respectivamente. Informe um caminho absoluto para os dados.

Encerre o JAR em execução antes de refazer o build integrado, pois o Windows pode manter o arquivo bloqueado.

## Documentação

- [FIN-002 — Modelagem financeira](docs/FIN-002-MODELAGEM-FINANCEIRA.md)
- [FIN-003 — Cadastros financeiros](docs/FIN-003-CADASTROS-FINANCEIROS.md)
- [FIN-004 — Receitas e despesas](docs/FIN-004-LANCAMENTOS-FINANCEIROS.md)
- [FIN-005 — Transferências financeiras](docs/FIN-005-TRANSFERENCIAS-FINANCEIRAS.md)
- [FIN-006 — Cartões e financiamentos](docs/FIN-006-CARTOES-E-FINANCIAMENTOS.md)
- [FIN-007 — Gestão PJ e impostos](docs/FIN-007-GESTAO-PJ-IMPOSTOS.md)
- [FIN-008 — Dashboard e relatórios](docs/FIN-008-DASHBOARD-RELATORIOS.md)
- [Arquitetura e compatibilidade da stack](docs/ARCHITECTURE.md)
- [Requisitos e decisões pendentes](docs/REQUIREMENTS.md)
- [Roadmap e critérios de entrega](docs/ROADMAP.md)
- [Instruções permanentes de desenvolvimento](AGENTS.md)
