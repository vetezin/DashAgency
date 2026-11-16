-- V09: Colunas Kanban e extensão de ProjetoServico

CREATE TABLE colunas_kanban (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    nome VARCHAR(50) NOT NULL,
    ordem INTEGER NOT NULL,
    essencial BOOLEAN NOT NULL DEFAULT false,
    CONSTRAINT uk_coluna_empresa_nome UNIQUE (empresa_id, nome),
    CONSTRAINT uk_coluna_empresa_ordem UNIQUE (empresa_id, ordem)
);

CREATE INDEX idx_colunas_kanban_empresa ON colunas_kanban(empresa_id);

-- Inicializar colunas essenciais para cada empresa existente
INSERT INTO colunas_kanban (empresa_id, nome, ordem, essencial)
SELECT id, 'Pendente', 1, true FROM empresas
UNION ALL
SELECT id, 'Em Andamento', 2, true FROM empresas
UNION ALL
SELECT id, 'Concluído', 3, true FROM empresas;

-- Adicionar coluna_id e ordem_na_coluna a projeto_servicos
ALTER TABLE projeto_servicos ADD COLUMN coluna_id BIGINT;
ALTER TABLE projeto_servicos ADD COLUMN ordem_na_coluna INTEGER;

-- Vincular todos os serviços existentes à coluna 'Pendente' da empresa correspondente
UPDATE projeto_servicos ps
SET coluna_id = ck.id,
    ordem_na_coluna = ps.id::INTEGER
FROM projetos p
JOIN colunas_kanban ck ON ck.empresa_id = p.empresa_id AND ck.nome = 'Pendente'
WHERE ps.projeto_id = p.id;

-- Tornar coluna_id obrigatória após popular
ALTER TABLE projeto_servicos ALTER COLUMN coluna_id SET NOT NULL;
ALTER TABLE projeto_servicos ADD CONSTRAINT fk_projeto_servico_coluna 
    FOREIGN KEY (coluna_id) REFERENCES colunas_kanban(id);

CREATE INDEX idx_projeto_servicos_coluna ON projeto_servicos(coluna_id);
