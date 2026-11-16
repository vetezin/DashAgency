-- Aplicar somente em banco vazio, isolado e descartável autorizado.
-- psql -X -v ON_ERROR_STOP=1 -v DESTINO_DESCARTAVEL_AUTORIZADO=true -f este-arquivo.sql
-- Não apontar para o volume persistente atual. Não executado automaticamente pelo Spring.
\if :{?DESTINO_DESCARTAVEL_AUTORIZADO}
\else
    \echo 'Exige confirmação explícita de destino descartável autorizado.'
    \quit 3
\endif
\if :DESTINO_DESCARTAVEL_AUTORIZADO
\else
    \quit 3
\endif

\ir ../../../main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql

DO $$
BEGIN
    IF to_regclass('public.orcamentos') IS NOT NULL OR EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'receitas' AND column_name = 'orcamento_id'
    ) OR EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'usuarios' AND column_name = 'modo_escuro'
    ) THEN
        RAISE EXCEPTION 'V01 não deve conter estrutura posterior';
    END IF;
END $$;

-- Receita realmente anterior à V02, não apenas uma inserção posterior com null.
INSERT INTO empresas (id, nome) VALUES (900001, 'Teste migration');
INSERT INTO clientes (id, empresa_id, nome) VALUES (900001, 900001, 'Cliente migration');
INSERT INTO projetos (id, empresa_id, cliente_id, nome, status)
VALUES (900001, 900001, 900001, 'Projeto migration', 'planejado');
INSERT INTO categorias (id, empresa_id, nome, tipo) VALUES (900001, 900001, 'Receita migration', 'receita');
INSERT INTO receitas (id, empresa_id, cliente_id, projeto_id, categoria_id, valor, valor_total,
    data_vencimento, status, grupo_parcelamento_id)
VALUES (900001, 900001, 900001, 900001, 900001, 10.00, 10.00,
    DATE '2028-02-29', 'pendente', '00000000-0000-0000-0000-000000000001');

\ir ../../../main/resources/migration/V02_CRIA_ORCAMENTOS.sql

\ir ../../../main/resources/migration/V03_ADICIONA_PREFERENCIAS_TEMA_USUARIO.sql

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM receitas WHERE id = 900001 AND orcamento_id IS NULL AND valor = 10.00) THEN
        RAISE EXCEPTION 'V02 não preservou a receita anterior sem vínculo';
    END IF;
    IF (SELECT count(*) FROM historico_migrations WHERE versao IN ('V01', 'V02', 'V03')) <> 3 THEN
        RAISE EXCEPTION 'Histórico de migrations incompleto';
    END IF;
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'usuarios' AND column_name = 'modo_escuro'
    ) THEN
        RAISE EXCEPTION 'V03 não aplicou modo_escuro';
    END IF;
END $$;

-- Deixa fixtures válidas para inspeção no banco descartável. Não remove banco/volume.
