ALTER TABLE transferencia ADD COLUMN chave_operacao UUID;
ALTER TABLE transferencia ADD CONSTRAINT uk_transferencia_chave_operacao UNIQUE (chave_operacao);
