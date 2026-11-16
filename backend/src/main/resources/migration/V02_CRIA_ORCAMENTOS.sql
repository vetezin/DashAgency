-- Aplicar somente após inventário e autorização específica do destino.
-- Executar com psql -v ON_ERROR_STOP=1 -f ...; DDL e histórico na mesma transação.
BEGIN;
SET LOCAL search_path TO public;

CREATE TABLE orcamentos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    descricao VARCHAR(200) NOT NULL,
    valor_total NUMERIC(12,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'rascunho',
    data_emissao DATE NOT NULL,
    data_validade DATE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_orcamentos_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT ck_orcamentos_descricao CHECK (char_length(btrim(descricao)) BETWEEN 2 AND 200),
    CONSTRAINT ck_orcamentos_valor_total CHECK (valor_total BETWEEN 0.01 AND 9999999999.99),
    CONSTRAINT ck_orcamentos_status CHECK (status IN ('rascunho', 'ativo', 'cancelado')),
    CONSTRAINT ck_orcamentos_datas CHECK (data_validade IS NULL OR data_validade >= data_emissao)
);

CREATE INDEX idx_orcamentos_empresa ON orcamentos(empresa_id);

ALTER TABLE receitas ADD COLUMN orcamento_id BIGINT;
ALTER TABLE receitas ADD CONSTRAINT fk_receitas_orcamento_empresa
    FOREIGN KEY (orcamento_id, empresa_id) REFERENCES orcamentos(id, empresa_id) ON DELETE RESTRICT;
CREATE INDEX idx_receitas_orcamento_empresa ON receitas(orcamento_id, empresa_id);

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V02', 'V02_CRIA_ORCAMENTOS.sql');
COMMIT;
