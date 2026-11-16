-- Aplicacao assistida: inventariar destino e obter backup antes de executar.
-- Orcamentos antigos precisam de cliente explicito. A migracao nao inventa destinatarios.
BEGIN;
SET LOCAL search_path TO public;

-- Chave composta de clientes ja existe desde V06.
ALTER TABLE projetos ADD CONSTRAINT uq_projetos_id_empresa UNIQUE (id, empresa_id);
ALTER TABLE orcamentos ADD COLUMN cliente_id BIGINT;

-- Recupera apenas vinculos inequivocos ja registrados nos lancamentos financeiros.
UPDATE orcamentos o SET cliente_id = origem.cliente_id
FROM (
    SELECT orcamento_id, empresa_id, min(cliente_id) AS cliente_id
    FROM receitas WHERE orcamento_id IS NOT NULL
    GROUP BY orcamento_id, empresa_id HAVING count(DISTINCT cliente_id) = 1
) origem
WHERE o.id = origem.orcamento_id AND o.empresa_id = origem.empresa_id;

DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM orcamentos WHERE cliente_id IS NULL) THEN
        RAISE EXCEPTION 'V08: existem orcamentos sem cliente identificavel. Defina mapeamento explicito antes da migracao; nenhum dado foi apagado.';
    END IF;
END $$;

ALTER TABLE orcamentos ALTER COLUMN cliente_id SET NOT NULL;
ALTER TABLE orcamentos ADD CONSTRAINT fk_orcamentos_cliente_empresa
    FOREIGN KEY (cliente_id, empresa_id) REFERENCES clientes(id, empresa_id) ON DELETE RESTRICT;
ALTER TABLE orcamentos RENAME COLUMN valor_total TO valor_sugerido;
ALTER TABLE orcamentos ADD COLUMN valor_final NUMERIC(12,2);
UPDATE orcamentos SET valor_final = valor_sugerido;
ALTER TABLE orcamentos ALTER COLUMN valor_final SET NOT NULL;
ALTER TABLE orcamentos ADD CONSTRAINT ck_orcamentos_valor_final
    CHECK (valor_final BETWEEN 0.01 AND 9999999999.99);
ALTER TABLE orcamentos DROP CONSTRAINT ck_orcamentos_status;
-- 'ativo' historico nao comprova aceite: permanece pendente para aprovacao explicita.
UPDATE orcamentos SET status = CASE WHEN status = 'cancelado' THEN 'reprovado' ELSE 'pendente' END;
ALTER TABLE orcamentos ALTER COLUMN status SET DEFAULT 'pendente';
ALTER TABLE orcamentos ADD CONSTRAINT ck_orcamentos_status
    CHECK (status IN ('pendente', 'aprovado', 'reprovado'));
ALTER TABLE orcamentos DROP COLUMN data_validade;
CREATE INDEX idx_orcamentos_cliente_empresa ON orcamentos(cliente_id, empresa_id);

ALTER TABLE projetos ADD COLUMN orcamento_id BIGINT;
ALTER TABLE projetos ADD COLUMN motivo_cancelamento TEXT;
ALTER TABLE projetos ADD CONSTRAINT fk_projetos_orcamento_empresa
    FOREIGN KEY (orcamento_id, empresa_id) REFERENCES orcamentos(id, empresa_id) ON DELETE RESTRICT;
ALTER TABLE projetos ADD CONSTRAINT uq_projetos_orcamento_empresa UNIQUE (orcamento_id, empresa_id);
-- NOT VALID preserva cancelamentos historicos sem fabricar justificativas; novas escritas sao validadas.
ALTER TABLE projetos ADD CONSTRAINT ck_projetos_motivo_cancelamento
    CHECK (status <> 'cancelado' OR (motivo_cancelamento IS NOT NULL AND char_length(btrim(motivo_cancelamento)) >= 50)) NOT VALID;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM projetos WHERE status = 'cancelado'
        AND (motivo_cancelamento IS NULL OR char_length(btrim(motivo_cancelamento)) < 50)) THEN
        ALTER TABLE projetos VALIDATE CONSTRAINT ck_projetos_motivo_cancelamento;
    END IF;
END $$;

CREATE TABLE projeto_servicos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    projeto_id BIGINT NOT NULL,
    servico_id BIGINT NOT NULL,
    descricao VARCHAR(200) NOT NULL,
    quantidade NUMERIC(12,3) NOT NULL,
    valor_unitario NUMERIC(12,2) NOT NULL,
    ordem INTEGER NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_projeto_servicos_projeto_empresa FOREIGN KEY (projeto_id, empresa_id)
        REFERENCES projetos(id, empresa_id) ON DELETE RESTRICT,
    CONSTRAINT fk_projeto_servicos_servico_empresa FOREIGN KEY (servico_id, empresa_id)
        REFERENCES servicos(id, empresa_id) ON DELETE RESTRICT,
    CONSTRAINT uq_projeto_servicos_ordem UNIQUE (projeto_id, empresa_id, ordem),
    CONSTRAINT ck_projeto_servicos_descricao CHECK (char_length(btrim(descricao)) BETWEEN 2 AND 200),
    CONSTRAINT ck_projeto_servicos_quantidade CHECK (quantidade > 0 AND quantidade <= 999999999.999),
    CONSTRAINT ck_projeto_servicos_valor_unitario CHECK (valor_unitario BETWEEN 0 AND 9999999999.99),
    CONSTRAINT ck_projeto_servicos_ordem CHECK (ordem >= 0)
);
CREATE INDEX idx_projeto_servicos_servico_empresa ON projeto_servicos(servico_id, empresa_id);
CREATE INDEX idx_projeto_servicos_empresa ON projeto_servicos(empresa_id);
INSERT INTO historico_migrations (versao, arquivo) VALUES ('V08', 'V08_CONVERTE_ORCAMENTO_EM_PROJETO.sql');
COMMIT;
