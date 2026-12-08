# FIN-007 — Gestão PJ e impostos

A tela Empresa (PJ) consulta o faturamento pelos lançamentos de receita PJ da competência. Recebimentos, despesas, tributos pagos e resultado líquido de caixa usam a data efetiva. Os tributos pagos já fazem parte das despesas. Transferências PJ–PF são consultadas em separado e usam o cadastro da FIN-005.

O Simples Nacional exige seleção explícita dos parâmetros vigentes e dos valores de receita tributável segregada e RBT12. A estimativa aplica à receita a alíquota efetiva calculada com a alíquota nominal e a parcela a deduzir parametrizadas. A faixa é validada. A ferramenta não resolve enquadramento, fator R, ano de início, sublimites, retenções ou segregações especiais. A validação e a apuração oficial continuam fora do aplicativo. [LC 123, art. 18](https://planalto.gov.br/ccivil_03/leis/lcp/lcp123.htm)

O INSS estimado aplica a alíquota cadastrada ao menor valor entre o pró-labore bruto e o teto de contribuição disponível depois da base já utilizada em outras fontes. A origem da base externa é informada pelo usuário. Complementações, contribuições patronais e outros regimes dependem de apuração externa. [Receita Federal](https://www.gov.br/receitafederal/pt-br/assuntos/orientacao-tributaria/tributos/contribuicoes-previdenciarias-pf)

A estimativa é arredondada ao centavo, separada do valor apurado e mantida como histórico. O registro manual de tributos admite confirmação sem estimativa. A confirmação de valor positivo cria uma despesa PJ gerenciada, com conta e categoria existentes e vencimento informado. Confirmar zero encerra a apuração sem despesa. Para pró-labore, o bruto fornece a base e a despesa usa o líquido confirmado. O pagamento integral usa a FIN-004. Ao registrar um pagamento de pró-labore como despesa, evite repetir o mesmo desembolso como transferência.

A migration V8 adiciona parâmetros com vigência mensal inclusiva e registros de obrigações com identificadores únicos por tipo, competência e referência. Um mesmo pró-labore admite uma estimativa de INSS vinculada. A confirmação bloqueia o registro e grava o vínculo com a despesa na mesma transação.

| Método | Rota |
| --- | --- |
| GET | `/api/v1/empresa?mes=AAAA-MM` |
| GET, POST | `/api/v1/empresa/parametros` |
| POST | `/api/v1/empresa/pro-labore` |
| POST | `/api/v1/empresa/tributos` |
| POST | `/api/v1/empresa/estimativas` |
| POST | `/api/v1/empresa/obrigacoes/{id}/apurar` |
| POST | `/api/v1/lancamentos/{id}/liquidar` |

Os valores no contrato são strings decimais. Datas de vencimento e pagamento são explícitas.
