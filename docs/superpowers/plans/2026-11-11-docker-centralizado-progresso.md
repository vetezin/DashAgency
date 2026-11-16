# SDD ledger — plan: docs/superpowers/plans/2026-11-11-docker-centralizado.md

Desenho e execução por subagente aprovados pelo usuário. Implementação em 2026-11-11; revisão independente estática concluída. Runtime atualizado: stack ahri-tech em execução com banco isolado, V01 explícita, API saudável e frontend testado via Playwright. Evidências e limitações em `.codex-tmp/validacao-local-ahri-tech.md`; registros de bloqueio abaixo são históricos.

## Rulings e decisões vinculantes

- Ruling: sem worktree, commits ou scripts SDD baseados em Git — workspace não é repositório, inicialização não autorizada. Backups em `.codex-tmp/docker-centralizado-before/`, manifest e relatório para revisão.
- Ruling: Task 1+2 executadas como lote infraestrutura/documentação — contratos acoplados; evita instruções transitórias incompatíveis.
- Ruling: decisões novas do usuário prevalecem — PostgreSQL 16; sem Flyway/executor próprio; aplicação assistida de SQL canônico `backend/src/main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql`, um underscore. Sem V02 fictícia ou alteração de domínio.
- Ruling: antigo schema.sql movido, não copiado — V01 preserva DDL/dados iniciais e acrescenta histórico, guarda para public vazio e transação com registro. Sem startup SQL; Hibernate validate mantido. Banco existente exige inventário e decisão de baseline/conversão antes de aplicação, sob risco de incompatibilidade/perda se ignorado.
- Ruling: V1–V10 históricos movidos byte a byte para `backend/legacy/sql-migrations/`; verificador movido para legacy/scripts e caminho ajustado — sequência com tabelas inglesas não produz esquema atual português. Não misturar com canônico.
- Ruling: projeto `dashboard` e volume explícito `dashboard_postgres_data` preservados — dev/base compartilham dados, risco documentado. Nenhum up, inventário de dados, migration ou remoção de volume executado.
- Ruling: modo local adicional base+dev+local põe backend/frontend no profile opt-in `container` — DB sozinho por padrão; instruções mandam parar containers antes de Java/Next locais. Sem XML de IDE.
- Ruling: dev usa Next com `--webpack` e WATCHPACK_POLLING — Next 16 usa Turbopack por padrão; polling Watchpack precisa do modo Webpack. Sem mudar package.json ou comportamento de produção.
- Ruling: revisão final fica para sessão controladora — subagente não pode criar próprios subagentes; não marcar revisão como concluída.

## Preflight e execução

- Instruções globais e plano/spec lidos. Nenhum AGENTS.md local encontrado por busca recursiva.
- `git status --short`: fatal, workspace sem repositório. Backups anteriores a qualquer alteração, sem ler .env real.
- Docker CLI 29.1.3, Compose 2.40.3; `docker version` falhou ao conectar `dockerDesktopLinuxEngine`. Docker Desktop não iniciado; dependências não instaladas.
- Context7 consultado: Compose (paths relativos ao primeiro arquivo, projeto e Dockerfile), Spring Boot 3.5.16 (`sql.init.mode=never`, Hibernate validate) e Next 16.2.9 (mesma linha 16.2 do projeto 16.2.6; flag --webpack), sem envio de código/segredos.

## Status

- [x] Task 1: infraestrutura centralizada, contextos originais, Dockerfiles, dev/debug/local e credenciais exemplo.
- [x] Task 2 implementação: documentação raiz/backend/docker/banco e IntelliJ atualizada; referências ativas substituídas; histórico identificado.
- [x] Compose `config --quiet`: base, dev, dev+debug e dev+local, exclusivamente env sintético explícito.
- [x] Checagem estrutural `.codex-tmp/docker-centralizado-check.ps1`: quatro modelos, paths, portas, mounts, profiles, proxy, volume, SQL domínio intacto, transação/histórico, dez legados idênticos, init desabilitado, exclusão .env.
- [x] Maven 3.9.11 instalado em cache, `-o --batch-mode --no-transfer-progress test`: BUILD SUCCESS; 77 testes, 0 falhas/erros, 10 integração ignorados (67 executados).
- [ ] Build de imagens, SQL em PostgreSQL, Hibernate startup, hot reload, debugger e E2E runtime — bloqueados por engine indisponível; não aprovados.
- [x] Revisão independente estática concluída: um P2 em comando PowerShell do histórico; nenhum outro defeito concreto identificado. Corrigido em docker/README.md usando SQL por stdin (`echo ... | psql` dentro de `sh -c`), sem aspas internas de agrupamento. Passagem de argumentos reproduzida com Python no PowerShell 5.1: comando completo preservado em argumento único. Execução real do SQL continua pendente.
- [ ] Validação runtime final — depende de engine disponível e inventário seguro. Manifest registra snapshot do implementador; correção posterior em docker/README.md e atualização deste ledger não fazem parte daquele snapshot.

Primeira execução da checagem estrutural falhou por modelo local omitir serviços de profile inativo. Ajustada geração do JSON local de inspeção com `--profile container`; comando sem profile confirmou apenas `db`. Nenhuma mudança de comportamento necessária.

## Entrega

Relatório: `.codex-tmp/docker-centralizado-report.md`. Manifest: `.codex-tmp/docker-centralizado-manifest.json`. Evidências: configs JSON sintéticos e log Maven em `.codex-tmp/`. Sem commit/push. Próximo passo: revisão independente; runtime somente após disponibilizar engine e autorização/inventário do banco.
