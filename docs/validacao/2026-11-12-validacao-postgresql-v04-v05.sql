-- Validacao isolada V04/V05 em banco descartavel (dashboard_validacao).
-- NAO usar no volume compartilhado. Cada verificacao testa constraint real do PostgreSQL.
-- Esperado: toda verificacao marcada [FALHA] deve emitir ERROR do PostgreSQL; [SUCESSO] nao deve falhar.
\set ON_ERROR_STOP off
\pset pager off

\echo '=== SETUP: empresas, usuarios, planos, orcamentos, servicos ==='
INSERT INTO empresas (nome, status, fuso_horario) VALUES ('EMPRESA A', 'ativa', 'America/Sao_Paulo');
INSERT INTO empresas (nome, status, fuso_horario) VALUES ('EMPRESA B', 'ativa', 'America/Sao_Paulo');
INSERT INTO usuarios (empresa_id, nome, nome_usuario, email, hash_senha, ativo, perfil)
SELECT id, 'User A', 'user.a', 'a@exemplo.invalid', 'x', TRUE, 'proprietario' FROM empresas WHERE nome='EMPRESA A';
INSERT INTO usuarios (empresa_id, nome, nome_usuario, email, hash_senha, ativo, perfil)
SELECT id, 'User B', 'user.b', 'b@exemplo.invalid', 'x', TRUE, 'proprietario' FROM empresas WHERE nome='EMPRESA B';
INSERT INTO planos (codigo, nome, preco_centavos, limite_usuarios, limite_clientes, ativo)
VALUES ('INI', 'Inicial', 0, 5, 50, TRUE);
INSERT INTO orcamentos (empresa_id, descricao, valor_total, status, data_emissao)
SELECT id, 'Orcamento A', 100.00, 'rascunho', CURRENT_DATE FROM empresas WHERE nome='EMPRESA A';
INSERT INTO orcamentos (empresa_id, descricao, valor_total, status, data_emissao)
SELECT id, 'Orcamento A2', 100.00, 'rascunho', CURRENT_DATE FROM empresas WHERE nome='EMPRESA A';
INSERT INTO orcamentos (empresa_id, descricao, valor_total, status, data_emissao)
SELECT id, 'Orcamento B', 200.00, 'rascunho', CURRENT_DATE FROM empresas WHERE nome='EMPRESA B';
INSERT INTO servicos (empresa_id, nome, preco_base)
SELECT id, 'Servico A', 50.00 FROM empresas WHERE nome='EMPRESA A';
INSERT INTO servicos (empresa_id, nome, preco_base)
SELECT id, 'Servico B', 60.00 FROM empresas WHERE nome='EMPRESA B';

\echo ''
\echo '=== T1 [FALHA] FK composta: servico de outra empresa no mesmo orcamento ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Tentativa invalida', 1, 10.00, 0
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A' AND s.nome = 'Servico B';

\echo ''
\echo '=== T2 [FALHA] FK composta: orcamento de outra empresa ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Tentativa invalida', 1, 10.00, 0
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento B' AND s.nome = 'Servico A';

\echo ''
\echo '=== T3 [SUCESSO] item valido da mesma empresa ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Item valido', 2, 50.00, 0
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A' AND s.nome = 'Servico A';

\echo ''
\echo '=== T4 [FALHA] UNIQUE (orcamento_id, empresa_id, ordem) ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Item duplicado', 1, 50.00, 0
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A' AND s.nome = 'Servico A';

\echo ''
\echo '=== T5 [SUCESSO] ordem 0 em outro orcamento da mesma empresa ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Outro orcamento', 1, 50.00, 0
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A2' AND s.nome = 'Servico A';

\echo ''
\echo '=== T6 [SUCESSO] mesmo servico em linhas distintas do mesmo orcamento ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Mesmo servico outra linha', 1, 50.00, 1
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A' AND s.nome = 'Servico A';

\echo ''
\echo '=== T7 [FALHA] quantidade <= 0 ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'Qtd invalida', 0, 50.00, 2
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A' AND s.nome = 'Servico A';

\echo ''
\echo '=== T8 [FALHA] descricao com 1 caractere ==='
INSERT INTO orcamento_servicos (empresa_id, orcamento_id, servico_id, descricao, quantidade, valor_unitario, ordem)
SELECT o.empresa_id, o.id, s.id, 'x', 1, 50.00, 2
FROM orcamentos o, servicos s
WHERE o.descricao = 'Orcamento A' AND s.nome = 'Servico A';

\echo ''
\echo '=== T9 [FALHA] preco_base acima do limite ==='
INSERT INTO servicos (empresa_id, nome, preco_base)
SELECT id, 'Servico Caro', 10000000000.00 FROM empresas WHERE nome='EMPRESA A';

\echo ''
\echo '=== T10 [FALHA] nome de servico com 1 caractere ==='
INSERT INTO servicos (empresa_id, nome, preco_base)
SELECT id, 'S', 10.00 FROM empresas WHERE nome='EMPRESA A';

\echo ''
\echo '=== T11 [FALHA] DELETE de orcamento com item contratado (RESTRICT) ==='
DELETE FROM orcamentos WHERE descricao = 'Orcamento A';

\echo ''
\echo '=== T12 [FALHA] DELETE de servico em uso (RESTRICT) ==='
DELETE FROM servicos WHERE nome = 'Servico A';

\echo ''
\echo '=== T13 [SUCESSO] DELETE de item contratado nao viola nada ==='
DELETE FROM orcamento_servicos WHERE descricao = 'Item valido';

\echo ''
\echo '=== T14 [FALHA] auditoria append-only: UPDATE bloqueado por trigger ==='
INSERT INTO auditoria_plataforma (ator_operacional, usuario_alvo_id, acao, motivo, ocorrido_em, antes, depois)
SELECT 'operador.test', id, 'conceder_superadmin', 'Teste de integridade', NOW(), '{}'::jsonb, '{}'::jsonb
FROM usuarios WHERE nome_usuario='user.a';
UPDATE auditoria_plataforma SET motivo = 'Tentativa de alteracao';

\echo ''
\echo '=== T15 [FALHA] auditoria append-only: DELETE bloqueado por trigger ==='
DELETE FROM auditoria_plataforma;

\echo ''
\echo '=== T16 [FALHA] concessao exige usuario existente (FK RESTRICT) ==='
INSERT INTO concessoes_plataforma (usuario_id, ativa) VALUES (999999, TRUE);

\echo ''
\echo '=== T17 [FALHA] concessao unica por usuario (UNIQUE) ==='
INSERT INTO concessoes_plataforma (usuario_id, ativa)
SELECT id, TRUE FROM usuarios WHERE nome_usuario = 'user.a';
INSERT INTO concessoes_plataforma (usuario_id, ativa)
SELECT id, FALSE FROM usuarios WHERE nome_usuario = 'user.a';

\echo ''
\echo '=== T18 [FALHA] auditoria sem ator (CHECK) ==='
INSERT INTO auditoria_plataforma (acao, motivo, ocorrido_em, antes, depois)
VALUES ('conceder_superadmin', 'Sem ator', NOW(), '{}'::jsonb, '{}'::jsonb);

\echo ''
\echo '=== T19 [FALHA] auditoria com acao sem alvo coerente (CHECK) ==='
INSERT INTO auditoria_plataforma (ator_operacional, usuario_alvo_id, acao, motivo, ocorrido_em, antes, depois)
SELECT 'operador.test', id, 'conceder_superadmin', 'Alvo invalido', NOW(), '{}'::jsonb, '{}'::jsonb
FROM usuarios WHERE nome_usuario='user.a';
INSERT INTO auditoria_plataforma (ator_operacional, empresa_id, acao, motivo, ocorrido_em, antes, depois)
SELECT 'operador.test', id, 'conceder_superadmin', 'Empresa em concessao', NOW(), '{}'::jsonb, '{}'::jsonb
FROM empresas WHERE nome='EMPRESA A';

\echo ''
\echo '=== T20 [FALHA] auditoria com campo fora da allowlist (CHECK) ==='
INSERT INTO auditoria_plataforma (ator_operacional, usuario_alvo_id, acao, motivo, ocorrido_em, antes, depois)
SELECT 'operador.test', id, 'conceder_superadmin', 'Campo extra', NOW(), '{"email":"a@b.invalid"}'::jsonb, '{}'::jsonb
FROM usuarios WHERE nome_usuario='user.a';

\echo ''
\echo '=== T21 [FALHA] auditoria com versoes inconsistentes (CHECK) ==='
INSERT INTO auditoria_plataforma (ator_operacional, empresa_id, assinatura_id, acao, motivo, ocorrido_em, antes, depois, versao_anterior, versao_posterior)
SELECT 'operador.test', a.empresa_id, a.id, 'ativar', 'Versao invalida', NOW(), '{}'::jsonb, '{}'::jsonb, 5, 5
FROM assinaturas a WHERE a.status = 'suspensa';

\echo ''
\echo '=== T22 [FALHA] status de assinatura invalido (CHECK) ==='
INSERT INTO assinaturas (empresa_id, plano_id, status) SELECT id, (SELECT MIN(id) FROM planos), 'inexistente' FROM empresas WHERE nome='EMPRESA A';

\echo ''
\echo '=== T23 [SUCESSO] status suspensa aceito e versao inicia em 0 ==='
INSERT INTO assinaturas (empresa_id, plano_id, status, inicia_em) SELECT id, (SELECT MIN(id) FROM planos), 'suspensa', NOW() FROM empresas WHERE nome='EMPRESA A';
SELECT id, status, versao, expira_em FROM assinaturas WHERE status='suspensa';

\echo ''
\echo '=== T24 [FALHA] concessao nao pode ser deletada em cascata de usuario (RESTRICT) ==='
DELETE FROM usuarios WHERE nome_usuario = 'user.a';

\echo ''
\echo '=== ESTADO FINAL (servicos/assinaturas com dados preservados) ==='
SELECT (SELECT count(*) FROM servicos) AS servicos,
       (SELECT count(*) FROM orcamento_servicos) AS orcamento_servicos,
       (SELECT count(*) FROM concessoes_plataforma) AS concessoes,
       (SELECT count(*) FROM auditoria_plataforma) AS auditoria,
       (SELECT count(*) FROM assinaturas) AS assinaturas,
       (SELECT count(*) FROM orcamentos) AS orcamentos;
