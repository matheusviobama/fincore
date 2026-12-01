# Instruções permanentes do FinCore

## Escopo e decisões

- Leia o README e os documentos relevantes em `docs/` antes de alterar o projeto. Respeite o escopo aprovado. A passagem do planejamento inicial para a implementação requer aprovação humana explícita.
- Registre mudanças arquiteturais e regras financeiras aprovadas nos documentos correspondentes. Leve ambiguidades com efeito financeiro ao responsável pelo produto antes de codificar a regra. Use dados sintéticos nas discussões, exemplos e verificações.

## Arquitetura e código

- Preserve o monólito modular e as fronteiras entre apresentação, aplicação, domínio e infraestrutura. Aplique SOLID e Clean Code com abstrações proporcionais ao problema. Evite ciclos, regras financeiras na interface e acesso direto aos repositórios internos de outro módulo.
- Use DTOs nos contratos da API e tratamento centralizado de exceções. Mantenha detalhes internos e dados sensíveis fora de respostas de erro e logs.
- Use `BigDecimal` construído a partir de representação decimal exata e colunas `DECIMAL` para valores monetários. Preserve os decimais no transporte. Proíba `double`, `float` e operações com `number` JavaScript nos cálculos financeiros. Aplique escala, arredondamento e moeda conforme regras aprovadas.
- Preserve a separação PF/PJ e previsto/realizado. Modele transferências de forma explícita, com consistência transacional e sem dupla contagem em totais de receitas e despesas.
- Separe dados de execução dos artefatos da aplicação. Use Flyway para evoluir o esquema e Hibernate para validá-lo. Preserve migrations já aplicadas e crie novas migrations para alterações. Considere compatibilidade com bases anteriores e restauração ao mudar a persistência.

## Ambiente, dados e verificação

- Preserve a execução local no Windows e sem dependências externas em tempo de execução. Mantenha versões estáveis e compatíveis, plugins e dependências reproduzíveis via Maven Wrapper e lockfile do npm.
- Exclua do controle de versão bancos locais, backups, planilhas financeiras, exportações reais, segredos, logs e artefatos de build. Verifique os padrões de exclusão antes do primeiro commit e após introduzir novos caminhos de dados.
- Valide regras financeiras com testes unitários e use testes de integração para migrations, persistência, operações atômicas e consultas relevantes. Antes de encerrar uma alteração, execute as verificações aplicáveis e relate limitações de validação.
