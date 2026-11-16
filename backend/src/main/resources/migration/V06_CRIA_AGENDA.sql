-- Aplicar somente apos inventario, backup e autorizacao especifica do destino.
-- PostgreSQL 16: SET NULL com lista de colunas preserva empresa/cliente.
-- Executar com psql -v ON_ERROR_STOP=1 -f ...; DDL e historico na mesma transacao.
BEGIN;
SET LOCAL search_path TO public;

-- Chaves adicionais nao alteram dados nem FKs existentes.
ALTER TABLE clientes ADD CONSTRAINT uq_clientes_id_empresa UNIQUE (id, empresa_id);
ALTER TABLE projetos ADD CONSTRAINT uq_projetos_id_empresa_cliente UNIQUE (id, empresa_id, cliente_id);

CREATE TABLE agenda_compromissos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    titulo VARCHAR(120) NOT NULL,
    data DATE NOT NULL,
    hora_inicio TIME(0),
    hora_fim TIME(0),
    dia_inteiro BOOLEAN NOT NULL,
    cliente_id BIGINT,
    projeto_id BIGINT,
    tipo VARCHAR(20) NOT NULL,
    observacoes VARCHAR(2000),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_agenda_titulo CHECK (char_length(btrim(titulo)) BETWEEN 1 AND 120),
    CONSTRAINT ck_agenda_tipo CHECK (tipo IN ('geral', 'reuniao', 'producao', 'entrega', 'atendimento', 'interno')),
    CONSTRAINT ck_agenda_horarios CHECK (
        (dia_inteiro AND hora_inicio IS NULL AND hora_fim IS NULL)
        OR (NOT dia_inteiro AND hora_inicio IS NOT NULL AND hora_fim IS NOT NULL
            AND hora_inicio < hora_fim AND hora_fim < TIME '24:00'
            AND EXTRACT(SECOND FROM hora_inicio) = 0 AND EXTRACT(SECOND FROM hora_fim) = 0)
    ),
    CONSTRAINT ck_agenda_projeto_cliente CHECK (projeto_id IS NULL OR cliente_id IS NOT NULL),
    CONSTRAINT fk_agenda_cliente_empresa FOREIGN KEY (cliente_id, empresa_id)
        REFERENCES clientes(id, empresa_id) ON DELETE SET NULL (cliente_id),
    CONSTRAINT fk_agenda_projeto_empresa_cliente FOREIGN KEY (projeto_id, empresa_id, cliente_id)
        REFERENCES projetos(id, empresa_id, cliente_id) ON DELETE SET NULL (projeto_id)
);

CREATE INDEX idx_agenda_empresa_data ON agenda_compromissos(empresa_id, data, id);
CREATE INDEX idx_agenda_cliente_empresa ON agenda_compromissos(cliente_id, empresa_id);
CREATE INDEX idx_agenda_projeto_empresa_cliente ON agenda_compromissos(projeto_id, empresa_id, cliente_id);

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V06', 'V06_CRIA_AGENDA.sql');
COMMIT;
