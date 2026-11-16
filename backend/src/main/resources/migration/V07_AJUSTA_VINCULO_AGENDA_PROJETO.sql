-- Aplicar apos V06, inventario, backup e autorizacao especifica do destino.
-- Executar com psql -v ON_ERROR_STOP=1 -f ...; DDL e historico na mesma transacao.
-- Cliente do compromisso vinculado acompanha a troca de cliente do projeto.
-- Mantem validacao composta de empresa/cliente e exclusao sem apagar compromisso.
BEGIN;
SET LOCAL search_path TO public;

ALTER TABLE agenda_compromissos DROP CONSTRAINT fk_agenda_projeto_empresa_cliente;
ALTER TABLE agenda_compromissos
    ADD CONSTRAINT fk_agenda_projeto_empresa_cliente
    FOREIGN KEY (projeto_id, empresa_id, cliente_id)
    REFERENCES projetos(id, empresa_id, cliente_id)
    ON UPDATE CASCADE ON DELETE SET NULL (projeto_id);

INSERT INTO historico_migrations (versao, arquivo)
VALUES ('V07', 'V07_AJUSTA_VINCULO_AGENDA_PROJETO.sql');
COMMIT;
