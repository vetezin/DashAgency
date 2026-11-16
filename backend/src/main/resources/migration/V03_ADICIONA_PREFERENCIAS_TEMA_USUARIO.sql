-- Aplicar antes de iniciar o backend atualizado, após inventário e backup.
-- Executar com psql -v ON_ERROR_STOP=1 -f ...; não reaplicar.
BEGIN;
SET LOCAL search_path TO public;

ALTER TABLE usuarios ADD COLUMN modo_escuro BOOLEAN NOT NULL DEFAULT FALSE;

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V03', 'V03_ADICIONA_PREFERENCIAS_TEMA_USUARIO.sql');
COMMIT;
