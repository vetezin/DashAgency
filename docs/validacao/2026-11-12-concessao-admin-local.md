# Concessão local de superadmin

Em 12/11/2026 usuário autorizou explicitamente conceder capacidade à conta admin previamente informada. Destino local: ahri-tech-db-1, volume dashboard_postgres_teste_data.

Identidade conferida antes: usuario 16, nome_usuario admin, empresa 16 Ahri tech, ativo; nenhuma concessão anterior. Operação SQL restrita e transacional, sem endpoint público ou seed, com lock do usuário e concessão, concessão e auditoria no mesmo COMMIT. Script: 2026-11-12-concessao-admin-local.sql (aborta se já ativa). Não foi executada através da primitiva Java; foi operação direta no PostgreSQL autorizado, seguindo os mesmos campos/ordem de locks.

Resultado real: usuario_id=16, ativa=true, auditoria_id=1, acao=conceder_superadmin. Motivo registra pedido explícito e limite de produção/MFA. Senha, perfil empresarial e assinatura não alterados.

Playwright com sessão existente confirmou seção Administração da plataforma em Configurações, com Empresas, Assinaturas e Auditoria. GET reais dos três endpoints administrativos via proxy retornaram HTTP 200 e envelope paginado. Sem token exposto. Nenhum comando de assinatura executado.

Conta compartilhada local autorizada como exceção; não equivale a conta dedicada/MFA de produção. Produção continua não liberada. Sem alteração de código, rebuild, migração ou commit (pasta sem Git).
