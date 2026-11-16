-- Aplicar somente apos inventario e autorizacao especifica do destino.
-- Executar com psql -v ON_ERROR_STOP=1 -f ...; DDL e historico na mesma transacao.
BEGIN;
SET LOCAL search_path TO public;

CREATE TABLE servicos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    nome VARCHAR(150) NOT NULL,
    descricao TEXT,
    preco_base NUMERIC(12,2) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_servicos_id_empresa UNIQUE (id, empresa_id),
    CONSTRAINT ck_servicos_nome CHECK (char_length(btrim(nome)) BETWEEN 2 AND 150),
    CONSTRAINT ck_servicos_preco_base CHECK (preco_base BETWEEN 0 AND 9999999999.99)
);

CREATE INDEX idx_servicos_empresa_status_nome ON servicos(empresa_id, ativo, nome, id);

CREATE TABLE orcamento_servicos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    orcamento_id BIGINT NOT NULL,
    servico_id BIGINT NOT NULL,
    descricao VARCHAR(200) NOT NULL,
    quantidade NUMERIC(12,3) NOT NULL,
    valor_unitario NUMERIC(12,2) NOT NULL,
    ordem INTEGER NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_orcamento_servicos_orcamento_empresa FOREIGN KEY (orcamento_id, empresa_id)
        REFERENCES orcamentos(id, empresa_id) ON DELETE RESTRICT,
    CONSTRAINT fk_orcamento_servicos_servico_empresa FOREIGN KEY (servico_id, empresa_id)
        REFERENCES servicos(id, empresa_id) ON DELETE RESTRICT,
    CONSTRAINT uq_orcamento_servicos_ordem UNIQUE (orcamento_id, empresa_id, ordem),
    CONSTRAINT ck_orcamento_servicos_descricao CHECK (char_length(btrim(descricao)) BETWEEN 2 AND 200),
    CONSTRAINT ck_orcamento_servicos_quantidade CHECK (quantidade > 0 AND quantidade <= 999999999.999),
    CONSTRAINT ck_orcamento_servicos_valor_unitario CHECK (valor_unitario BETWEEN 0 AND 9999999999.99),
    CONSTRAINT ck_orcamento_servicos_ordem CHECK (ordem >= 0)
);

CREATE INDEX idx_orcamento_servicos_empresa ON orcamento_servicos(empresa_id);
CREATE INDEX idx_orcamento_servicos_servico_empresa ON orcamento_servicos(servico_id, empresa_id);

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V04', 'V04_CRIA_SERVICOS.sql');
COMMIT;
