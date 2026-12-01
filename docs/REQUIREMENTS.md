# Requisitos do FinCore

O FinCore deverá substituir progressivamente a planilha e manter histórico de movimentações. A coluna de decisões reúne perguntas que exigem validação humana antes de implementar a regra correspondente.

## Escopo funcional

| ID | Capacidade prevista | Decisões de negócio pendentes |
| --- | --- | --- |
| RF-01 | Dashboard financeiro | Quais indicadores, filtros, horizontes e comparações são prioritários? Como calcular o saldo mensal disponível e o saldo inicial? |
| RF-02 | Receitas | Quais origens, datas e campos são obrigatórios? Há recebimento parcial, estorno ou receita parcelada? |
| RF-03 | Despesas | Quais campos se aplicam a consumo, honorários e outros pagamentos? Como tratar reembolsos, cancelamentos e rateios PF/PJ? |
| RF-04 | Categorias | Haverá hierarquia e categorias compartilhadas? Como tratar categorias desativadas com histórico? |
| RF-05 | Contas financeiras | Quais tipos de conta, titulares, limites, saldos iniciais e regras de arquivamento serão necessários? Há mais de uma entidade PJ? |
| RF-06 | Controle de pagamentos | Quando um lançamento é considerado liquidado? São aceitos múltiplos pagamentos, diferenças de valor, descontos, multas, juros ou estornos? |
| RF-07 | Recorrências | Quais frequências e como tratar finais de mês, feriados, exceções e edições de ocorrências futuras? |
| RF-08 | Impostos e taxas | FinCore registra valores informados e estimados ou deve calcular obrigações? Quem informa valores e vencimentos de INSS, DAS e demais tributos? |
| RF-09 | Transferências | Entre quais contas e contextos são permitidas? Como tratar tarifas, datas diferentes, aportes e retiradas PF/PJ? |
| RF-10 | Fechamento mensal | Fechar bloqueia lançamentos, gera um retrato do período ou ambos? Quem pode reabrir e como registrar ajustes retroativos? |
| RF-11 | Relatórios mensais e anuais | Usar caixa, competência ou ambas as visões? Quais comparações, dimensões, subtotais e critérios de consolidação PF/PJ são necessários? |
| RF-12 | Projeções | Qual horizonte? Quais regras para receitas incertas, recorrências, parcelas e cenários? Como apresentar premissas? |
| RF-13 | Importação e exportação de planilhas | Quais formatos, abas e colunas? Como interpretar fórmulas, datas e valores? Como reconhecer duplicidades e validar saldos de abertura? |
| RF-14 | Backup e restauração | Onde salvar, com que frequência e retenção? Haverá criptografia? Quais versões devem ser restauráveis e qual perda de dados é aceitável? |
| RF-15 | Aplicativo Windows | Quais versões e arquiteturas de Windows, preferências por EXE/MSI, instalação por usuário e fluxo de atualização? |

## Regras transversais a definir

- **Cartões.** A despesa é reconhecida na compra, no fechamento, no pagamento ou conforme a visão do relatório? Como refletir faturas, compras parceladas, pagamento parcial, taxas e estornos sem duplicar totais?
- **Financiamentos e empréstimos.** Basta controlar as parcelas informadas ou é necessário modelar amortização, saldo devedor, juros, seguros e antecipações? Como registrar renegociações e separar principal e encargos onde aplicável?
- **Datas e valores.** Quais datas devem coexistir (competência, vencimento e liquidação)? Qual data delimita cada relatório? Quais moedas, escala, limites, tratamento de sinal e arredondamento devem ser aceitos?
- **Histórico e correções.** Quais mudanças precisam de trilha de auditoria? Quando permitir editar, estornar, excluir ou inativar? Como manter rastreabilidade da origem de registros importados?
- **Acesso local.** O uso será individual ou compartilhado? Qual proteção é necessária para interface, base, exportações e backups?

## Restrições confirmadas

- Executar no Windows e persistir os dados localmente, sem dependência de serviços externos durante o uso.
- Manter PF e PJ identificáveis, preservar previsto e realizado e impedir que o principal de transferências seja contado como receita ou despesa.
- Manter precisão decimal nos cálculos e evoluir o esquema usando migrations.
- Proteger dados financeiros reais e segredos contra inclusão no controle de versão. Usar apenas exemplos sintéticos nos artefatos de desenvolvimento.

Para validar o primeiro fluxo de negócio, preparar um mês sintético com contas PF/PJ, receita, despesa prevista e paga, transferência e saldos esperados por conta e por contexto. Pedir aprovação dos números, das datas de referência e do tratamento de diferenças antes de transformar o exemplo em regra.
