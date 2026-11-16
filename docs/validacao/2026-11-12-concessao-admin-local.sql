-- Operacao local autorizada pelo usuario em 12/11/2026; nao e migration/seed.
-- Destino conferido: ahri-tech-db-1 / dashboard_postgres_teste_data.
-- Nao reaplicar: aborta se concessao ja existir ativa.
BEGIN;
SET LOCAL TIME ZONE 'UTC';
DO $$
DECLARE
    alvo bigint;
    anterior boolean;
BEGIN
    SELECT u.id INTO STRICT alvo FROM usuarios u JOIN empresas e ON e.id=u.empresa_id
    WHERE u.id=16 AND u.nome_usuario='admin' AND u.empresa_id=16 AND u.ativo=true AND e.nome='Ahri tech'
    FOR UPDATE OF u;
    SELECT ativa INTO anterior FROM concessoes_plataforma WHERE usuario_id=alvo FOR UPDATE;
    IF anterior IS TRUE THEN RAISE EXCEPTION 'Concessao ja ativa; operacao nao reaplicada'; END IF;
    INSERT INTO concessoes_plataforma(usuario_id, ativa) VALUES(alvo, true)
    ON CONFLICT(usuario_id) DO UPDATE SET ativa=true, versao=concessoes_plataforma.versao+1, atualizado_em=NOW();
    INSERT INTO auditoria_plataforma(ator_operacional, usuario_alvo_id, acao, motivo, ocorrido_em, antes, depois)
    VALUES('opencode:operacao-local', alvo, 'conceder_superadmin',
      'Concessao local na conta admin solicitada explicitamente pelo usuario em 12/11/2026. Producao nao liberada; MFA pendente.',
      NOW(), jsonb_build_object('usuario_id',alvo,'ativa',coalesce(anterior,false)), jsonb_build_object('usuario_id',alvo,'ativa',true));
END $$;
COMMIT;
SELECT c.usuario_id, c.ativa, a.id AS auditoria_id, a.acao
FROM concessoes_plataforma c JOIN auditoria_plataforma a ON a.usuario_alvo_id=c.usuario_id
WHERE c.usuario_id=16 AND a.acao='conceder_superadmin' ORDER BY a.id DESC LIMIT 1;
