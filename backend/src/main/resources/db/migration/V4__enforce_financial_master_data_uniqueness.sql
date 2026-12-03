
-- Normalização do nome das contas financeiras
ALTER TABLE conta_financeira
    ADD COLUMN nome_normalizado VARCHAR(300)
        GENERATED ALWAYS AS (UPPER(TRIM(nome)));

-- Impede contas duplicadas dentro do mesmo contexto
ALTER TABLE conta_financeira
    ADD CONSTRAINT uk_conta_nome_contexto_normalizado
        UNIQUE (nome_normalizado, contexto);


-- Normalização do nome das categorias
ALTER TABLE categoria
    ADD COLUMN nome_normalizado VARCHAR(300)
        GENERATED ALWAYS AS (UPPER(TRIM(nome)));

-- Impede categorias duplicadas dentro do mesmo tipo
ALTER TABLE categoria
    ADD CONSTRAINT uk_categoria_nome_tipo_normalizado
        UNIQUE (nome_normalizado, tipo);
