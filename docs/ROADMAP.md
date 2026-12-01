# Roadmap incremental

A fase 0 foi aprovada e a fundação foi implementada em FIN-001. Cada incremento posterior depende da aprovação do escopo e das regras financeiras que utiliza. A ordem prioriza um fluxo pequeno conciliável antes de relatórios e automações.

| Fase | Entrega | Critério de saída |
| --- | --- | --- |
| 0. Planejamento | Inventário, proposta de arquitetura, requisitos e riscos | Revisão humana dos documentos e aprovação explícita para iniciar |
| 1. Fundação | Git e exclusões locais, Maven Wrapper, Spring Boot, Angular/PrimeNG, configuração local, H2 persistente com migration técnica e resposta HTTP de saúde | Builds reproduzíveis, UI comunica com a API, base reabre após reinício e dados de execução ficam fora do Git |
| 2. Primeiro fluxo financeiro | Categorias, contas, receitas, despesas, baixas, transferências e dashboard inicial | Um mês sintético concilia por conta e por contexto, com previsto e realizado distinguíveis e transferências sem dupla contagem |
| 3. Compromissos futuros | Recorrências, tributos, faturas, financiamentos e empréstimos com a granularidade aprovada | Casos de referência de vencimentos, parcelas, pagamentos e ajustes preservam histórico e totais |
| 4. Análise mensal e anual | Fechamento, comparativos, relatórios e projeções, com gráficos | Relatórios conciliam com os movimentos e as projeções mostram premissas aprovadas |
| 5. Planilhas e proteção de dados | Importação com prévia e validações, exportação, backup e restauração | Reimportação segue a política aprovada, totais migram corretamente e uma falha de restauração preserva a base anterior |
| 6. Distribuição e piloto | Launcher e pacote Windows via jpackage, guia de instalação e atualização | Instalação e atualização em Windows limpo, operação offline e restauração testada antes de utilizar dados reais |

## Próxima etapa após aprovação

Acordar com o responsável pelo produto o primeiro mês sintético e as regras mínimas de conta, PF/PJ, moeda, datas, liquidação, transferência e saldo antes da modelagem financeira.

Reservar a prova de empacotamento com `jpackage` para a etapa de distribuição. Revisar o suporte do Angular, as condições do PrimeNG e a compatibilidade Flyway/H2 antes do piloto. Programar a entrada de dados reais somente após testar backup, restauração e atualização sobre uma base representativa.
