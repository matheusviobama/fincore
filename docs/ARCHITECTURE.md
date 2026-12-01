# Arquitetura do FinCore

## Stack de referência

Compatibilidade documental consultada em 01/12/2026. A fundação fixa as versões no parent do Spring Boot, no Maven Wrapper e no lockfile do npm.

| Componente | Proposta e compatibilidade |
| --- | --- |
| Java, Spring Boot e Maven | Java 21 LTS, Spring Boot 4.2.0 GA e Maven Wrapper com Maven 3.9.16. O Boot 4.2 suporta Java 21 e requer Maven 3.6.3 ou superior. [Requisitos do Spring Boot](https://docs.spring.io/spring-boot/system-requirements.html), [histórico do Maven](https://maven.apache.org/docs/history) |
| Persistência e testes | BOM do Boot 4.2.0 gerencia Spring Data JPA 4.2.0, H2 2.5.252, Flyway 12.11.0, JUnit Jupiter 6.1.3 e Mockito 5.24.0. Validar migration real com o driver H2 em modo arquivo. [BOM do Boot](https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html), [Flyway para H2](https://documentation.red-gate.com/flyway/reference/database-driver-reference/h2) |
| Angular e TypeScript | Angular e CLI 21.x, TypeScript 5.9.x e RxJS 7.x a partir de 7.4, com Node 24 LTS. O Node 24.13.0 observado atende à série 21. A série 22 requer ao menos Node 24.15.0 no ramo 24. Angular 21 tem LTS até junho de 2027. [Matriz Angular](https://angular.dev/reference/versions), [ciclo de suporte](https://angular.dev/reference/releases) |
| Componentes visuais | PrimeNG 21.x alinhado ao Angular 21, usando componentes e tema distribuídos com o aplicativo. Validar patches, dependências pares e condições da edição escolhida no bootstrap. Reavaliar a atualização antes do fim do suporte, considerando a mudança de licenciamento da série 22. [Roadmap PrimeNG 21](https://v21.primeng.org/roadmap), [migração para v22](https://primeng.dev/migration/v22) |
| Gráficos | Chart.js 4.x integrado diretamente a componentes Angular quando houver relatórios. O componente Chart do PrimeNG já tem remoção prevista na série 24. [Chart.js](https://www.chartjs.org/docs/latest/), [migração PrimeNG](https://primeng.dev/migration/v22) |
| Distribuição | `jpackage` do JDK 21 com runtime incluído. Validar primeiro `app-image`, depois instalador Windows EXE ou MSI com uma versão do WiX aceita pelo JDK adotado. [Guia Oracle](https://docs.oracle.com/en/java/javase/21/jpackage/packaging-overview.html) |

O inventário de versões efetivas fica no [README](../README.md). O Flyway 12.11.0 executou V1 e reabriu H2 2.5.252 nos testes. Ele emite um aviso porque sua versão verificada mais recente é H2 2.3.232. Reavaliar esse par antes de operar sobre dados reais ou introduzir migrations financeiras.

## Fundação implementada em FIN-001

- O módulo técnico `br.com.fincore.system.presentation` publica o DTO de estado e trata erros com `ProblemDetail`. O endpoint retorna `UP` ou `DEGRADED` e a disponibilidade obtida por uma consulta simples. O Actuator expõe apenas saúde sem detalhes.
- O Flyway cria apenas `system_metadata`. Testes automatizados validam V1 e a retenção de um registro técnico após fechar e reabrir a base temporária. Hibernate usa `validate` e aguarda os futuros mapeamentos de domínio.
- Spring e Angular escutam em loopback. O Angular usa um proxy de desenvolvimento para `/api/**`; na distribuição, o perfil Maven `integrated` inclui os artefatos Angular como recursos estáticos. Spring encaminha apenas as rotas de página conhecidas a `index.html`, preservando erros de API e recursos ausentes.
- A interface usa componentes standalone, tema Aura, preferência de tema no navegador e locale `pt-BR`. O JAR inclui os avisos de licença gerados pelo Angular e a licença do PrimeIcons. Chart.js consta das dependências para uso quando houver dados aprovados para relatórios.
- Os perfis `local` e `dev` usam diretórios separados por padrão. Apenas `dev` expõe o console H2. O perfil `test` usa base em memória por padrão. O caminho de dados pode ser substituído por um diretório absoluto.

## Estrutura prevista para evolução

```text
fincore/
├── README.md
├── AGENTS.md
├── .gitignore
├── docs/
├── scripts/
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd / .mvn/
│   └── src/
│       ├── main/java/<pacote-base>/<modulo>/
│       │   ├── presentation/
│       │   ├── application/
│       │   ├── domain/
│       │   └── infrastructure/
│       ├── main/resources/db/migration/
│       └── test/
├── frontend/
│   ├── angular.json
│   ├── package.json
│   ├── package-lock.json
│   └── src/app/
│       ├── core/
│       ├── shared/
│       └── features/
└── packaging/windows/
```

Criar diretórios conforme houver código ou configuração que os use. Dados locais ficam fora da árvore versionada.

## Backend

- Uma aplicação Spring Boot, um processo e uma base H2 embarcada em modo arquivo. Organizar por capacidade, com módulos iniciais de cadastros (contas e categorias) e movimentações (receitas, despesas, liquidações e transferências). Agrupar relatórios, fechamento, projeções, planilhas e manutenção conforme os fluxos forem aprovados. Evitar ciclos entre módulos e acessar capacidades vizinhas por contratos de aplicação.
- Apresentação recebe e valida DTOs REST. Aplicação coordena casos de uso e transações. Domínio concentra invariantes e políticas aprovadas. Infraestrutura implementa persistência JPA, migrations e acesso a arquivos. Introduzir interfaces apenas onde esclareçam uma fronteira. Usar tratamento centralizado de erros com `ProblemDetail` e códigos estáveis para o cliente.
- Representar valores em `BigDecimal` e SQL `DECIMAL`. Transportar valores monetários como texto decimal canônico e separar formatação regional. Confirmar escala, limites e pontos de arredondamento antes do primeiro esquema financeiro.
- Modelar previsto e realizado como informações distintas e vinculáveis. Manter contexto PF/PJ explícito. Registrar saídas e entradas de uma transferência na mesma transação. Consultas de receitas e despesas excluem o principal transferido e extratos de conta refletem os respectivos movimentos.
- Flyway controla o esquema. Hibernate valida o mapeamento. Manter testes de inicialização e atualização de uma base representativa. Para gravações sujeitas a repetição ou concorrência, validar a atomicidade e definir proteção contra duplicação conforme o fluxo.

## Frontend e execução local

- SPA Angular com componentes standalone, rotas por funcionalidade, formulários reativos e serviços HTTP tipados. `core/` abriga integração global e composição, `shared/` contém elementos realmente reutilizados e `features/` agrupa telas e serviços de cada fluxo. Começar com estado local por funcionalidade.
- O servidor fornece totais, valores e séries conforme as regras aprovadas. Preservar valores exatos em formulários, tabelas e rótulos. Converter apenas as coordenadas necessárias para renderização no Chart.js e manter uma alternativa textual para os gráficos.
- Em desenvolvimento, usar proxy do Angular para `/api`. Na distribuição, servir SPA, recursos locais e API na mesma origem, com bind explícito em loopback. Limitar origens e hosts aceitos e proteger operações de escrita contra requisições vindas de outras origens. Definir autenticação e acesso ao computador com o usuário antes do piloto.
- Propor base sob `%LOCALAPPDATA%\FinCore`, com caminho absoluto configurável e uma instância gravadora por base. Desabilitar console H2 e modo servidor na entrega. Preparar configuração de diretório e ciclo de manutenção para backup consistente, validação de restauração em área isolada e preservação da base anterior em caso de falha.
- Validar o launcher Windows com ciclo de iniciar, abrir o navegador, sinalizar falha de porta e encerrar. Separar dados do diretório de instalação para suportar atualização e desinstalação.

## Riscos e validações

| Risco | Validação planejada |
| --- | --- |
| Node da IDE indisponível em terminal independente ou frontend fora de suporte durante o projeto | Confirmar Node suportado no bootstrap e estabelecer revisão de suporte e licenciamento antes do piloto |
| Vulnerabilidades moderadas nas dependências de desenvolvimento do Angular CLI | A auditoria da fundação encontrou dez alertas moderados no conjunto completo e zero no conjunto de produção. Rever ao atualizar a série 21, sem downgrade de versão principal |
| Compatibilidade documental divergir do runtime | Compilar, iniciar, migrar e reabrir o H2 após reinício com os patches escolhidos |
| Totais inconsistentes por arredondamento, datas, transferências ou faturas | Aprovar exemplos conciliados e testar totais por conta, período e contexto |
| Arquivo H2 bloqueado, migration parcial ou backup inconsistente | Testar segunda instância, interrupções, atualização e restauração antes do uso com dados reais |
| Exposição de informações pelo navegador, logs ou arquivos locais | Validar bind, origem, proteção de escrita, permissões e retenção conforme requisitos aprovados |
| Dados legados e reimportações duplicarem movimentos | Usar planilha sintética representativa, prévia e reconciliação com os totais aprovados |
| Instalador falhar por WiX, caminhos com acentos, portas ou atualização | Testar em Windows limpo e em perfil sem privilégios elevados, com caminhos reais de usuário e atualização sobre uma instalação existente |
