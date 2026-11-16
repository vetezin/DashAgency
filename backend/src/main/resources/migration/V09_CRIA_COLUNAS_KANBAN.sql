-- V09_CRIA_COLUNAS_KANBAN.sql
BEGIN;
SET LOCAL search_path TO public;

CREATE TABLE IF NOT EXISTS colunas_kanban (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    nome VARCHAR(50) NOT NULL,
    ordem INTEGER NOT NULL,
    essencial BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uk_coluna_empresa_nome UNIQUE (empresa_id, nome),
    CONSTRAINT uk_coluna_empresa_ordem UNIQUE (empresa_id, ordem)
);

CREATE INDEX IF NOT EXISTS idx_colunas_kanban_empresa ON colunas_kanban(empresa_id);

-- Inicializar colunas essenciais para cada empresa existente caso nao tenham
INSERT INTO colunas_kanban (empresa_id, nome, ordem, essencial)
SELECT e.id, c.nome, c.ordem, true
FROM empresas e
CROSS JOIN (
    SELECT 'Pendente' AS nome, 1 AS ordem
    UNION ALL SELECT 'Em Andamento', 2
    UNION ALL SELECT 'Concluído', 3
) c
WHERE NOT EXISTS (
    SELECT 1 FROM colunas_kanban ck WHERE ck.empresa_id = e.id AND ck.nome = c.nome
);

-- Adicionar coluna_id e ordem_na_coluna a projeto_servicos
ALTER TABLE projeto_servicos ADD COLUMN IF NOT EXISTS coluna_id BIGINT;
ALTER TABLE projeto_servicos ADD COLUMN IF NOT EXISTS ordem_na_coluna INTEGER;

-- Vincular todos os servicos existentes a coluna 'Pendente' da empresa correspondente
UPDATE projeto_servicos ps
SET coluna_id = ck.id,
    ordem_na_coluna = COALESCE(ps.ordem_na_coluna, ps.id::INTEGER)
FROM projetos p
JOIN colunas_kanban ck ON ck.empresa_id = p.empresa_id AND ck.nome = 'Pendente'
WHERE ps.projeto_id = p.id AND ps.coluna_id IS NULL;

-- Tornar coluna_id obrigatoria e adicionar FK/Index
ALTER TABLE projeto_servicos ALTER COLUMN coluna_id SET NOT NULL;

DO $$ BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_projeto_servico_coluna'
    ) THEN
        ALTER TABLE projeto_servicos ADD CONSTRAINT fk_projeto_servico_coluna 
            FOREIGN KEY (coluna_id) REFERENCES colunas_kanban(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_projeto_servicos_coluna ON projeto_servicos(coluna_id);

INSERT INTO historico_migrations (versao, arquivo) VALUES ('V09', 'V09_CRIA_COLUNAS_KANBAN.sql');
COMMIT;
