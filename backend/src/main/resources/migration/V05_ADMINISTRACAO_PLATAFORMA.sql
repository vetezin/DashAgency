-- PREPARADA, NAO APLICADA. Gate serial: integrar @Version e SUSPENSA no Java antes de uso.
-- Somente apos V04 estabilizada, inventario, backup e autorizacao especifica do destino.
-- psql -v ON_ERROR_STOP=1 -f ...; nunca executar no startup. Sem concessao seed/default.
BEGIN;
SET LOCAL search_path TO public;
SET LOCAL TIME ZONE 'UTC';
LOCK TABLE historico_migrations IN EXCLUSIVE MODE;
DO $$
BEGIN
    IF (SELECT count(*) FROM historico_migrations WHERE versao IN ('V01', 'V02', 'V03', 'V04')) <> 4 THEN
        RAISE EXCEPTION 'V05 exige historico V01-V04 completo';
    END IF;
    IF EXISTS (SELECT 1 FROM historico_migrations WHERE versao = 'V05') THEN
        RAISE EXCEPTION 'V05 ja aplicada; nao reaplicar';
    END IF;
END $$;

CREATE TABLE concessoes_plataforma (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL UNIQUE REFERENCES usuarios(id) ON DELETE RESTRICT,
    ativa BOOLEAN NOT NULL DEFAULT FALSE,
    versao BIGINT NOT NULL DEFAULT 0 CHECK (versao >= 0),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Evolucao preparada para integracao posterior; preserva expira_em NULL legado e demais dados.
ALTER TABLE assinaturas ADD COLUMN versao BIGINT NOT NULL DEFAULT 0 CHECK (versao >= 0);
ALTER TABLE assinaturas DROP CONSTRAINT assinaturas_status_check;
ALTER TABLE assinaturas ADD CONSTRAINT assinaturas_status_check
    CHECK (status IN ('pendente', 'ativa', 'expirada', 'cancelada', 'avaliacao', 'suspensa'));
ALTER TABLE assinaturas ADD CONSTRAINT uq_assinaturas_id_empresa UNIQUE (id, empresa_id);

CREATE TABLE auditoria_plataforma (
    id BIGSERIAL PRIMARY KEY,
    ator_usuario_id BIGINT REFERENCES usuarios(id) ON DELETE RESTRICT,
    ator_operacional VARCHAR(120),
    empresa_id BIGINT REFERENCES empresas(id) ON DELETE RESTRICT,
    assinatura_id BIGINT REFERENCES assinaturas(id) ON DELETE RESTRICT,
    usuario_alvo_id BIGINT REFERENCES usuarios(id) ON DELETE RESTRICT,
    acao VARCHAR(30) NOT NULL,
    motivo VARCHAR(500) NOT NULL CHECK (char_length(btrim(motivo)) BETWEEN 1 AND 500),
    ocorrido_em TIMESTAMPTZ NOT NULL,
    antes JSONB NOT NULL,
    depois JSONB NOT NULL,
    versao_anterior BIGINT,
    versao_posterior BIGINT,
    CONSTRAINT fk_auditoria_assinatura_empresa FOREIGN KEY (assinatura_id, empresa_id)
        REFERENCES assinaturas(id, empresa_id) ON DELETE RESTRICT,
    CONSTRAINT ck_auditoria_ator CHECK (
        (ator_usuario_id IS NOT NULL AND ator_operacional IS NULL) OR
        (ator_usuario_id IS NULL AND ator_operacional IS NOT NULL AND ator_operacional ~ '^[A-Za-z0-9._:@/-]{1,120}$')
    ),
    CONSTRAINT ck_auditoria_alvo CHECK (
        (acao IN ('conceder_superadmin', 'revogar_superadmin') AND usuario_alvo_id IS NOT NULL
            AND empresa_id IS NULL AND assinatura_id IS NULL) OR
        (acao IN ('ativar', 'suspender', 'reativar', 'alterar_validade') AND usuario_alvo_id IS NULL
            AND empresa_id IS NOT NULL AND assinatura_id IS NOT NULL)
    ),
    CONSTRAINT ck_auditoria_versoes CHECK (
        (versao_anterior IS NULL AND versao_posterior IS NULL) OR
        (versao_anterior IS NOT NULL AND versao_posterior IS NOT NULL
            AND versao_anterior >= 0 AND versao_posterior = versao_anterior + 1)
    ),
    CONSTRAINT ck_auditoria_dados CHECK (
        jsonb_typeof(antes) = 'object' AND jsonb_typeof(depois) = 'object'
        AND antes - ARRAY['empresa_id','assinatura_id','usuario_id','status','inicia_em','expira_em','versao','ativa']::text[] = '{}'::jsonb
        AND depois - ARRAY['empresa_id','assinatura_id','usuario_id','status','inicia_em','expira_em','versao','ativa']::text[] = '{}'::jsonb
        AND NOT jsonb_path_exists(antes, '$.* ? (@.type() == "object" || @.type() == "array")')
        AND NOT jsonb_path_exists(depois, '$.* ? (@.type() == "object" || @.type() == "array")')
    )
);
CREATE INDEX idx_auditoria_empresa_instante ON auditoria_plataforma(empresa_id, ocorrido_em DESC, id DESC);
CREATE INDEX idx_auditoria_ator_instante ON auditoria_plataforma(ator_usuario_id, ocorrido_em DESC, id DESC);
CREATE INDEX idx_auditoria_operacional_instante ON auditoria_plataforma(ator_operacional, ocorrido_em DESC, id DESC);

-- Defesa append-only contra DML acidental; dono do banco ainda pode alterar DDL.
CREATE FUNCTION impedir_mutacao_auditoria_plataforma() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Auditoria da plataforma e append-only';
END $$;
CREATE TRIGGER bloquear_mutacao_auditoria_plataforma
    BEFORE UPDATE OR DELETE OR TRUNCATE ON auditoria_plataforma
    FOR EACH STATEMENT EXECUTE FUNCTION impedir_mutacao_auditoria_plataforma();

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V05', 'V05_ADMINISTRACAO_PLATAFORMA.sql');
COMMIT;
