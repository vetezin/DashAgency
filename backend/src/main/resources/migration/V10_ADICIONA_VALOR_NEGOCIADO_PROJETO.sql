BEGIN;
SET LOCAL search_path TO public;

-- Preserva projetos históricos sem um valor negociado registrado.
ALTER TABLE projetos ADD COLUMN valor_negociado NUMERIC(12,2);

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V10', 'V10_ADICIONA_VALOR_NEGOCIADO_PROJETO.sql');
COMMIT;
