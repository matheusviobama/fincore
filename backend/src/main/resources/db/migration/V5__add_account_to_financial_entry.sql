ALTER TABLE lancamento_financeiro ADD COLUMN conta_id BIGINT;

ALTER TABLE lancamento_financeiro ADD CONSTRAINT fk_lancamento_conta
    FOREIGN KEY (conta_id) REFERENCES conta_financeira (id);

CREATE INDEX idx_lancamento_conta ON lancamento_financeiro (conta_id);
