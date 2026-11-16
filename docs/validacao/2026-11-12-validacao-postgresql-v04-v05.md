# Validação PostgreSQL — V04 (serviços) e V05 (administração da plataforma)

**Data:** 12/11/2026
**Executor:** coordenador
**Escopo:** aplicação das migrações no banco local do Docker e prova real de constraints, rollback e idempotência.

## 1. Inventário anterior (antes de qualquer DDL)

| Item | Valor observado |
|---|---|
| Servidor | PostgreSQL 16.14 (alpine, musl) |
| Volume | `dashboard_postgres_teste_data` (confirmado por `docker inspect ahri-tech-db-1`; nome anterior neste documento estava incorreto) |
| `historico_migrations` | V01, V02, V03 aplicadas |
| Tabelas | 11 (sem `servicos`, `orcamento_servicos`, `concessoes_plataforma`, `auditoria_plataforma`) |
| `empresas` | 15 |
| `usuarios` | 15 |
| `assinaturas` | 15, **sem coluna `versao`**, status só `pendente`/`ativa`/`expirada`/`cancelada`/`avaliacao` |
| `expira_em` legado | nulo preservado nas assinaturas existentes |

Conclusão do inventário: nenhuma parte de V04/V05 estava aplicada; `ddl-auto: validate` impediria o backend novo de subir sem elas.

## 2. Backup

| Item | Valor |
|---|---|
| Arquivo | `docs/validacao/backups/pre-v04-v05-20261112-154835.dump` |
| Formato | custom (`pg_dump -Fc`), gzip, dump version 1.15-0 |
| Tamanho | 48.885 bytes |
| Verificação | `pg_restore --list` → 121 entradas TOC, sem erro |
| Origem | `pg_dump` executado dentro do container `ahri-tech-db-1` antes de qualquer DDL |

## 3. Aplicação no volume compartilhado (autorizada pelo usuário)

Sequência serial, `psql -v ON_ERROR_STOP=1`, DDL e registro de versão na mesma transação.

| Ordem | Arquivo | Resultado |
|---|---|---|
| 1 | `V04_CRIA_SERVICOS.sql` | BEGIN…COMMIT, exit 0 |
| 2 | `V05_ADMINISTRACAO_PLATAFORMA.sql` | BEGIN…COMMIT, exit 0 |

Estado depois:

```
versao | arquivo
V01 | V01_CRIA_ESTRUTURA_INICIAL.sql
V02 | V02_CRIA_ORCAMENTOS.sql
V03 | V03_ADICIONA_PREFERENCIAS_TEMA_USUARIO.sql
V04 | V04_CRIA_SERVICOS.sql
V05 | V05_ADMINISTRACAO_PLATAFORMA.sql
```

- `servicos` = 0, `orcamento_servicos` = 0, `concessoes_plataforma` = 0, `auditoria_plataforma` = 0.
- `assinaturas.versao` criada com `DEFAULT 0`; linhas existentes mantidas com `versao = 0`.
- `expira_em` nulo legado **preservado**.
- **Nenhuma concessão seed**: `concessoes_plataforma` vazio, nenhuma conta promovida.

## 4. Prova real de constraints (banco descartável `dashboard_validacao`)

Banco separado, criado do zero aplicando V01→V05 em ordem. Script: `docs/validacao/2026-11-12-validacao-postgresql-v04-v05.sql`.

Todas as 24 verificaçõesgiveis deram o resultado esperado.

| # | Verificação | Esperado | Resultado real |
|---|---|---|---|
| T1 | FK composta: serviço de outra empresa no mesmo orçamento | FALHA | ERROR `Key (servico_id, empresa_id)=(2, 1) is not present in table "servicos"` |
| T2 | FK composta: orçamento de outra empresa | FALHA | ERROR `Key (servico_id, empresa_id)=(1, 2) is not present in table "servicos"` |
| T3 | Item válido da mesma empresa | SUCESSO | INSERT aceito |
| T4 | UNIQUE `(orcamento_id, empresa_id, ordem)` | FALHA | ERROR `duplicate key value violates unique constraint "uq_orcamento_servicos_ordem"` |
| T5 | Ordem 0 em outro orçamento da mesma empresa | SUCESSO | INSERT aceito |
| T6 | Mesmo serviço em linhas distintas do mesmo orçamento | SUCESSO | INSERT aceito |
| T7 | `quantidade <= 0` | FALHA | ERROR `violates check constraint` |
| T8 | `descricao` com 1 caractere | FALHA | ERROR `violates check constraint` |
| T9 | `preco_base` acima do limite | FALHA | ERROR `numeric field overflow` (precision 12, scale 2) |
| T10 | `nome` de serviço com 1 caractere | FALHA | ERROR `violates check constraint "ck_servicos_nome"` |
| T11 | DELETE de orçamento com item contratado | FALHA | ERROR `violates foreign key constraint` (RESTRICT) |
| T12 | DELETE de serviço em uso | FALHA | ERROR `violates foreign key constraint` (RESTRICT) |
| T13 | DELETE de item contratado | SUCESSO | DELETE aceito |
| T14 | Auditoria append-only — UPDATE | FALHA | ERROR `Auditoria da plataforma e append-only` (trigger) |
| T15 | Auditoria append-only — DELETE | FALHA | ERROR `Auditoria da plataforma e append-only` (trigger) |
| T16 | Concessão com usuário inexistente | FALHA | ERROR `violates foreign key constraint` (RESTRICT) |
| T17 | Concessão única por usuário | FALHA | ERROR `duplicate key value violates unique constraint` |
| T18 | Auditoria sem ator | FALHA | ERROR `violates check constraint` (`ck_auditoria_ator`) |
| T19 | Auditoria com ação sem alvo coerente | FALHA | ERROR `violates check constraint` (`ck_auditoria_alvo`) |
| T20 | Auditoria com campo fora da allowlist | FALHA | ERROR `violates check constraint` (`ck_auditoria_dados`) |
| T21 | Auditoria com versões inconsistentes | FALHA | ERROR `violates check constraint` (`ck_auditoria_versoes`) |
| T22 | Status de assinatura inválido | FALHA | ERROR `violates check constraint` |
| T23 | Status `suspensa` aceito, `versao` inicia em 0 | SUCESSO | INSERT aceito; `versao = 0` |
| T24 | DELETE de usuário com concessão (RESTRICT) | FALHA | ERROR `Key (id)=(1) is still referenced from table "concessoes_plataforma"` |

Estado final do banco descartável: 2 serviços, 2 itens de orçamento, 1 concessão, 2 auditorias, 1 assinatura, 3 orçamentos — compatível com o que o script criou.

## 5. Idempotência

| Cenário | Resultado |
|---|---|
| Reaplicar V05 no banco já migrado | ERROR `V05 ja aplicada; nao reaplicar`, exit 3, transação abortada sem DDL parcial |
| Reaplicar V04 no banco já migrado | ERROR `relation "servicos" already exists`, exit 3, transação abortada sem DDL parcial |

`historico_migrations` continuou com exatamente uma linha por versão (V01–V05).

## 6. Limites desta validação

- Prova **lógica** de constraints, rollback de DDL e idempotência. **Não** prova rollback físico de transação de aplicação Java nem concorrência entre duas transações HTTP — ambos continuam pendentes de teste com backend real.
- Concorrência de `reorder` (UNIQUE de ordem sob escrita simultânea) e lock pessimista da assinatura continuam sem prova real; planejados na integração com o backend.
- Banco de validação é descartável e foi isolado do volume compartilhado; o volume compartilhado só recebeu V04 e V05.
- Nenhuma concessão de superadmin criada; provisionamento e MFA continuam pendentes de decisão do usuário.
