-- Somente banco vazio, após inventário. Não é conversão nem baseline de legado.
-- Executar com psql -v ON_ERROR_STOP=1 -f ...; DDL e histórico na mesma transação.
BEGIN;
SET LOCAL search_path TO public;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_tables WHERE schemaname = 'public') THEN
        RAISE EXCEPTION 'V01 exige schema public vazio; inventarie o banco antes de continuar';
    END IF;
END $$;

CREATE TABLE historico_migrations (
    versao VARCHAR(10) PRIMARY KEY,
    arquivo VARCHAR(255) NOT NULL UNIQUE,
    aplicado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    aplicado_por VARCHAR(255) NOT NULL DEFAULT CURRENT_USER
);

CREATE TABLE empresas (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ativa' CHECK (status IN ('ativa', 'inativa', 'bloqueada')),
    cnpj VARCHAR(14) UNIQUE,
    email VARCHAR(255),
    telefone VARCHAR(11),
    endereco VARCHAR(255),
    site VARCHAR(255),
    fuso_horario VARCHAR(50) NOT NULL DEFAULT 'America/Sao_Paulo',
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE usuarios (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    nome VARCHAR(120) NOT NULL,
    nome_usuario VARCHAR(30) NOT NULL CHECK (nome_usuario ~ '^[a-z0-9._-]{3,30}$'),
    email VARCHAR(255) NOT NULL UNIQUE,
    hash_senha VARCHAR(255) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    perfil VARCHAR(20) NOT NULL DEFAULT 'proprietario' CHECK (perfil IN ('proprietario', 'administrador', 'membro')),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE planos (
    id BIGSERIAL PRIMARY KEY,
    codigo VARCHAR(50) NOT NULL UNIQUE,
    nome VARCHAR(120) NOT NULL,
    preco_centavos INTEGER NOT NULL DEFAULT 0,
    limite_usuarios INTEGER NOT NULL DEFAULT 1,
    limite_clientes INTEGER NOT NULL DEFAULT 10,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE assinaturas (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL UNIQUE REFERENCES empresas(id) ON DELETE CASCADE,
    plano_id BIGINT NOT NULL REFERENCES planos(id),
    status VARCHAR(20) NOT NULL CHECK (status IN ('pendente', 'ativa', 'expirada', 'cancelada', 'avaliacao')),
    inicia_em TIMESTAMPTZ,
    expira_em TIMESTAMPTZ,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE clientes (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    nome VARCHAR(120) NOT NULL,
    nome_empresa VARCHAR(120) NOT NULL DEFAULT '',
    documento VARCHAR(14) NOT NULL DEFAULT '',
    email VARCHAR(255),
    telefone VARCHAR(11) NOT NULL DEFAULT '',
    endereco VARCHAR(255),
    observacoes TEXT,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE projetos (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    cliente_id BIGINT NOT NULL REFERENCES clientes(id),
    nome VARCHAR(120) NOT NULL,
    receita_prevista NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (receita_prevista >= 0),
    custo_previsto NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (custo_previsto >= 0),
    status VARCHAR(30) NOT NULL CHECK (status IN ('planejado', 'ativo', 'pausado', 'concluido', 'cancelado')),
    descricao TEXT,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE categorias (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    nome VARCHAR(80) NOT NULL,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('receita', 'despesa')),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE receitas (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    cliente_id BIGINT NOT NULL REFERENCES clientes(id),
    projeto_id BIGINT NOT NULL REFERENCES projetos(id),
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    valor NUMERIC(12,2) NOT NULL CHECK (valor > 0),
    valor_total NUMERIC(12,2) NOT NULL CHECK (valor_total > 0),
    data_vencimento DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('recebida', 'pendente', 'cancelada')),
    descricao VARCHAR(255),
    grupo_parcelamento_id UUID NOT NULL,
    numero_parcela INTEGER NOT NULL DEFAULT 1 CHECK (numero_parcela >= 1),
    quantidade_parcelas INTEGER NOT NULL DEFAULT 1 CHECK (quantidade_parcelas BETWEEN 1 AND 60),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_receitas_sequencia_parcelas CHECK (numero_parcela <= quantidade_parcelas)
);

CREATE TABLE despesas (
    id BIGSERIAL PRIMARY KEY,
    empresa_id BIGINT NOT NULL REFERENCES empresas(id),
    projeto_id BIGINT NOT NULL REFERENCES projetos(id),
    categoria_id BIGINT NOT NULL REFERENCES categorias(id),
    valor NUMERIC(12,2) NOT NULL CHECK (valor > 0),
    valor_total NUMERIC(12,2) NOT NULL CHECK (valor_total > 0),
    data_vencimento DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('paga', 'pendente', 'cancelada')),
    descricao VARCHAR(255),
    grupo_parcelamento_id UUID NOT NULL,
    numero_parcela INTEGER NOT NULL DEFAULT 1 CHECK (numero_parcela >= 1),
    quantidade_parcelas INTEGER NOT NULL DEFAULT 1 CHECK (quantidade_parcelas BETWEEN 1 AND 60),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_despesas_sequencia_parcelas CHECK (numero_parcela <= quantidade_parcelas)
);

CREATE UNIQUE INDEX uq_usuarios_nome_usuario ON usuarios(LOWER(nome_usuario));
CREATE UNIQUE INDEX uq_clientes_empresa_email ON clientes(empresa_id, LOWER(email)) WHERE email IS NOT NULL;
CREATE UNIQUE INDEX uq_clientes_empresa_documento ON clientes(empresa_id, documento) WHERE documento <> '';
CREATE UNIQUE INDEX uq_projetos_empresa_nome ON projetos(empresa_id, LOWER(nome));
CREATE UNIQUE INDEX uq_categorias_empresa_tipo_nome ON categorias(empresa_id, tipo, LOWER(nome));

CREATE INDEX idx_assinaturas_status ON assinaturas(status);
CREATE INDEX idx_clientes_empresa ON clientes(empresa_id);
CREATE INDEX idx_projetos_empresa ON projetos(empresa_id);
CREATE INDEX idx_projetos_cliente ON projetos(cliente_id);
CREATE INDEX idx_categorias_empresa ON categorias(empresa_id);
CREATE INDEX idx_receitas_empresa ON receitas(empresa_id);
CREATE INDEX idx_receitas_vencimento ON receitas(data_vencimento);
CREATE INDEX idx_receitas_projeto ON receitas(projeto_id);
CREATE INDEX idx_receitas_categoria ON receitas(categoria_id);
CREATE INDEX idx_receitas_grupo ON receitas(grupo_parcelamento_id);
CREATE INDEX idx_despesas_empresa ON despesas(empresa_id);
CREATE INDEX idx_despesas_vencimento ON despesas(data_vencimento);
CREATE INDEX idx_despesas_projeto ON despesas(projeto_id);
CREATE INDEX idx_despesas_categoria ON despesas(categoria_id);
CREATE INDEX idx_despesas_grupo ON despesas(grupo_parcelamento_id);

INSERT INTO planos (codigo, nome, preco_centavos, limite_usuarios, limite_clientes, ativo)
SELECT 'starter', 'Inicial', 0, 3, 20, TRUE
WHERE NOT EXISTS (SELECT 1 FROM planos WHERE codigo = 'starter')
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V01', 'V01_CRIA_ESTRUTURA_INICIAL.sql');
COMMIT;
