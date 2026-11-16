# Orçamentos — consolidação de validação (2026-11-11)

## Autorização B + E2E executada — banco atual `dashboard_db` (2026-11-12 ~01:40–02:00 UTC)
Executor: subagente dedicado. Detalhes completos em `.superpowers/sdd/orcamentos-2026-11-11/current-db-validation-report.md`.

- **Preflight aprovado:** V01+V03 aplicadas, V02 ausente; backend `ahri-tech-backend-1` estava exited(1) com causa confirmada `missing table [orcamentos]`; nenhuma divergência de schema. `dashboard-db-1` nunca iniciado.
- **Backup antes de qualquer DDL:** `pg_dump` via docker exec → `%TEMP%\opencode\dashboard_db_backup_antes_v02_20261111.sql` (87.410 bytes, SHA-256 `9F7441D0…6AC132C`, dump completo).
- **V02 aplicada com sucesso** no `dashboard_db` (`ahri-tech-db-1`, 15433): transação única, `ON_ERROR_STOP=1`, BEGIN→COMMIT sem erro; pós-verificação 100% (tabela, 4 checks, UNIQUE composta, FK RESTRICT em `receitas`, índices, `historico_migrations` com V01/V02/V03). Nenhum DROP.
- **Backend recriado com código local:** `docker compose build backend` (Maven dentro da imagem; nada no host, `target/` intocado) + `up -d backend` somente do serviço backend. Bootstrap limpo, health 200 via proxy, conta demo `audit.e2e.local` autenticou. Frontend e db não recriados.
- **E2E real via API (sem mocks), parcial na UI:** validação 9/9; filtros 6/6 (extremos inclusivos, período invertido 422); transições 7/7 (cancelado terminal 409); 404/401/409/204 conformes; receita parcelada 201 com `orcamento_id` propagado às 3 parcelas, preservado no PUT sem o campo, alteração rejeitada com 422; DELETE com vínculo 409 (FK ativa); isolamento de segunda empresa OK (404 cross-company). Limpeza completa na ordem da FK; estado final = pré-teste (0 orçamentos, 9 receitas pré-existentes intactas, contas demo preservadas).
- **Bloqueio de UI:** a imagem do frontend em execução é anterior ao código local (build 00:30Z < código ~01:07Z) — sem campos Emissão/Validade nem filtros de emissão; criação pela UI dá 422. Rebuild do frontend NÃO estava autorizado → cenários de UI pendentes de `docker compose build frontend` + `up -d frontend` com autorização.
- **403 leitor pendente:** nenhuma conta com perfil `membro` existe e não há endpoint para criar usuários convidados.
- **Anomalia registrada:** orçamentos de teste ids 3/5 tiveram status alterado (01:50:55/01:51:05Z) sem requisição documentada do agente; `pg_stat_activity` só backend/psql; impacto limitado a dados de teste já excluídos; pré-existentes verificados intactos. Causa não determinada — possível atividade concorrente no ambiente.

## Retomada com V03 autorizada — integrações e suíte APROVADAS, 22:45 -03:00
Mesmo destino descartável (`dashboard-orcamentos-validacao-20261111`, banco `orcamentos_validacao_20261111`, 127.0.0.1:15434, PostgreSQL 16.14 local sem pull, armazenamento exclusivamente tmpfs confirmado por inspect + `/proc/mounts`). Sequência **V01 + fixture legada + V02 + V03: exit 0** com asserts de ausência de estrutura posterior em V01, receita legada preservada com vínculo null, histórico com 3 migrations e `modo_escuro` presente.

- **15 integrações: Tests run: 15, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 14.081 s** (Surefire XML 22:45:26). Bootstrap Hibernate passou; FK composta, mapping JPA, preservação legada, concorrência e cenários HTTP aprovados neste destino.
- **Suíte completa `mvnw.cmd -o test`: BUILD SUCCESS — Tests run: 136, Failures: 0, Errors: 0, Skipped: 0**, Total time 22.558s (suite.log 22:45:26).
- Suíte offline anterior (22:10, 107 aprovados/15 skipped) era **sem banco** — integrações puladas; registro abaixo permanece histórico. Esta execução não recalculou percentuais globais.
- Limpeza: container removido em finally, `TEST_DATABASE_*`/`POSTGRES_PASSWORD` ausentes; `ahri-tech-db-1` intacta/healthy, `dashboard-db-1` Created. Correções só no script temporário de execução (cmd /c com redirect e `cd /d` para tolerar stderr do Maven e cwd); nenhum código de produção, migration ou roteiro alterado além do roteiro opt-in estendido com V03 conforme autorização.
- E2E real e autorização B (banco atual) foram concedidas e executadas em seguida — ver seção "Autorização B + E2E executada" no topo.

## Retomada após autorização A — 22:28 -03:00
**Validação parcial, bloqueio real identificado.** V01+fixture legada+V02 executados com psql `ON_ERROR_STOP=1` no container exclusivo `dashboard-orcamentos-validacao-20261111`, PostgreSQL 16.14 local sem pull, banco `orcamentos_validacao_20261111`, porta livre 127.0.0.1:15434. Inspect e `/proc/mounts` confirmaram somente tmpfs, sem volumes/binds. Roteiro confirmou estrutura ausente em V01 e receita anterior preservada com vínculo null após V02.

`mvnw.cmd -o -Dtest=IntegracaoBackendTest test`: Surefire registrou **15 tests, 0 failures, 15 errors, 0 skipped** às 22:28:34. Hibernate abortou bootstrap: `Schema-validation: missing column [modo_escuro] in table [usuarios]`. Código atual exige coluna da migration **V03** preexistente, fora da autorização explícita A recebida para V01/V02. V03 não aplicada; nenhum ALTER improvisado ou validate desativado. Suíte completa não executada após erro; FK/JPA/concorrência e cenários HTTP ainda não aprovados.

Container removido e credenciais/TEST_DATABASE_* limpos em finally. Seis tentativas sequenciais do mesmo recurso, cinco abortadas antes de SQL por guardas/diagnóstico de cópia tmpfs; nenhuma alteração em banco atual. Detalhes de erros, solução de cópia sem mounts host, comandos e limpeza em `.superpowers/sdd/orcamentos-2026-11-11/isolated-validation-report.md`. Somente documentação alterada; histórico abaixo preservado. **Próxima decisão:** autorizar V03 existente somente no destino descartável para repetir 15 integrações e suíte. Autorização B e E2E continuam ausentes. Mocks anteriores continuam mocks.

## Estado histórico — antes da autorização A
Implementação das Tasks 1–4 preparada e revisada por tarefa conforme seus relatórios/ledger. **Entrega integrada não concluída.** Task 2 PostgreSQL e Task 5 banco/E2E permanecem pendentes. Revisão final independente posterior aprovou aderência e qualidade estáticas, sem achados acionáveis (`.superpowers/sdd/orcamentos-2026-11-11/final-review.md`); não substitui integração real. Nenhum percentual global novo foi calculado. Os 92% do relatório anterior são históricos, não medição deste módulo.

Lidos brief Task 5, relatórios Tasks 1–4 e progress.md antes da investigação. Plano consultado apenas por itens de checklist, não lido integralmente. Esta etapa alterou documentação; nenhum arquivo de produção, SQL ou dependência alterado.

## Evidência executada nesta etapa
Em 2026-11-11, suíte concluída às 22:10:51 -03:00, diretório `backend`:

```powershell
if (Test-Path Env:TEST_DATABASE_URL) {
    throw 'TEST_DATABASE_URL presente: suíte bloqueada para impedir acesso ao banco.'
}
.\mvnw.cmd -o test
```

Resultado: exit 0, **BUILD SUCCESS**, 136 casos contabilizados, **121 executados/aprovados**, 0 failures, 0 errors, **15 skipped** em `IntegracaoBackendTest`. Condição de classe `@EnabledIfEnvironmentVariable(named = "TEST_DATABASE_URL", matches = ".+")` conferida. TEST_DATABASE_URL/USERNAME/PASSWORD ausentes; nenhum valor de credencial impresso. Avisos Mockito/Byte Buddy de agente dinâmico e JVM class sharing permanecem. Surefire gera evidência normal em `backend/target/surefire-reports/`.

No diretório `frontend`:

```powershell
.\node_modules\.bin\tsc.cmd --noEmit
```

Resultado: exit 0, sem saída. Build não repetido: Task 4 já registrou `npm.cmd run build`, exit 0, 21/21 páginas; após correção local de rolagem foram repetidos TypeScript e testes visuais, não build. Portanto build é evidência anterior, não execução desta etapa nem build posterior à correção de classes.

## Evidência herdada, sem reclassificação como integração
- Task 1: DTO/serviço, 33 testes focais aprovados, compile aprovado; limites monetários, datas civis, presença/null, transições, empresa autenticada e período. Não executa query PostgreSQL nem HTTP real do módulo.
- Task 2: V02 aditiva/transacional e vínculo JPA preparados; roteiro V01+fixture legada+V02 e testes de FK/concorrência escritos, **não executados**. Não houve ciclo RED/GREEN funcional de persistência.
- Task 3: testes locais de DTO/serviço comprovam propagação/preservação de vínculo e conflito simulado; cenário integrado compilado, ignorado. Flush com exceção simulada não prova FK nem corrida real.
- Task 4: MCP Playwright no frontend local `http://localhost:3001`, com todas chamadas `/backend-api/api/**` interceptadas. Campos, status terminal, payload de criação/edição da receita, mensagens e rolagem 375x667/375x480 exercitados conforme relatório. **Mocks não provam API, autenticação, isolamento, banco, filtros inclusivos ou persistência.** Nem todos cenários do roteiro foram executados.
- Revisões por tarefa aprovadas conforme `progress.md`; não substituem revisão final independente da entrega atual.

## Destino observado — inspeção somente leitura
Comandos: `docker ps -a --format "{{.Names}}|{{.Image}}|{{.Status}}|{{.Ports}}"`; `docker inspect` filtrado em memória para nomes de banco/usuário, host sem credenciais, mounts, labels e estado. Nenhum dump de ambiente/segredos gravado. Lidos `docker/compose.yml`, `docker/compose.teste.yml`, `application.yml` e roteiro de teste.

- Projeto Compose `ahri-tech`.
- `ahri-tech-db-1`: `postgres:16-alpine`, running/healthy, host **127.0.0.1:15433**, porta interna 5432; banco configurado **dashboard_db**, usuário **dashboard_user**; volume persistente **dashboard_postgres_teste_data** em `/var/lib/postgresql/data`.
- `ahri-tech-backend-1`: **exited (1)**, não disponível; datasource configurado **db:5432/dashboard_db**. Motivo da saída não diagnosticado nesta etapa; não inferir que V02 é a causa.
- `ahri-tech-frontend-1`: running, **127.0.0.1:3000**, `INTERNAL_API_BASE_URL=http://backend:8000`. Frontend rodando não significa API pronta nem imagem alinhada ao código local.
- `dashboard-db-1`: **created**, sem porta publicada observada, também monta **dashboard_postgres_teste_data**. Não iniciar: compartilha armazenamento com banco ativo. Nenhum container novo criado.
- Preservar tanto **dashboard_postgres_teste_data** quanto **dashboard_postgres_data**. Nome “teste” não torna volume vazio ou descartável; estado de DDL/histórico **não consultado**.
- Java/Docker disponíveis; `psql` ausente no PATH do host. Maven wrapper e tsc local funcionais, sem instalações.
- Projeto usa migrations manuais, `ddl-auto=validate`, `spring.sql.init.mode=never`; não aplicar V02 por suposto automatismo nem reiniciar backend como atalho. Spring não executa o roteiro de teste automaticamente.

## Solicitação de autorização — decisões separadas
Nada abaixo foi executado. Autorizar A **não autoriza B**. Recomenda-se concluir A antes de decidir B.

### A. PostgreSQL novo, isolado e descartável para integração
Solicitação sugerida:

> Autoriza criar um único container PostgreSQL 16 descartável `dashboard-orcamentos-validacao-20261111`, banco `orcamentos_validacao_20261111`, armazenamento exclusivamente tmpfs (sem volumes/bind mounts existentes), porta sugerida `127.0.0.1:15434` somente após verificar disponibilidade? Autoriza nele V01, fixture legada, V02 e suíte integrada com dados sintéticos? Autoriza remover somente esse novo container ao terminar, sem comandos de remoção de volumes?

Sequência após confirmação: verificar nome/porta livres e imagem local (sem pull/instalação não autorizada); criar recurso explicitamente aprovado com credencial temporária fora de relatórios; confirmar host/banco/mounts; disponibilizar a árvore `backend/src` preservando caminhos relativos em área temporária **desse container**; usar `psql` da imagem com o roteiro abaixo; conferir exit status e evidências; definir TEST_DATABASE_* no processo somente para esse destino; executar Maven offline; remover variáveis ao fim. O roteiro mantém fixtures e a suíte cadastra empresas: não usar destino atual. Iniciar runtime E2E isolado exige autorização/configuração própria, sem apontar frontend inadvertidamente para banco atual.

Forma futura do comando dentro do novo container, após disponibilização da árvore (NÃO executado):

```text
psql -X -v ON_ERROR_STOP=1 -v DESTINO_DESCARTAVEL_AUTORIZADO=true -U <usuario_temporario> -d orcamentos_validacao_20261111 -f /validacao/src/test/resources/migration/orcamentos-v01-v02.sql
```

O roteiro usa `\ir ../../../main/resources/migration/...`; copiar somente o arquivo de teste quebraria os includes. `psql` do container evita instalação no host. Credenciais nunca em argumentos/relatórios. Depois, `TEST_DATABASE_URL=jdbc:postgresql://127.0.0.1:15434/orcamentos_validacao_20261111` e usuário/senha temporários por ambiente, seguidos de `.\mvnw.cmd -o test` no backend. São instruções condicionais, não recursos criados.

Riscos: consumo temporário de CPU/memória/porta; tmpfs perde todos os dados quando recurso termina; testes fazem escritas e locks no destino; erros devem interromper execução. Somente esse recurso será descartável, nunca volumes atuais.

### B. Aplicar V02 separadamente no banco atual
Solicitação sugerida:

> Após A e análise dos resultados, autoriza conexão de preflight/backup e aplicação **somente** de `backend/src/main/resources/migration/V02_CRIA_ORCAMENTOS.sql` no banco `dashboard_db`, container `ahri-tech-db-1`, Compose `ahri-tech`, host `127.0.0.1:15433`, volume persistente `dashboard_postgres_teste_data`? Autoriza depois iniciar/recriar o backend desse Compose e disponibilizar frontend atualizado para E2E, preservando contas demo e ambos volumes existentes? Confirmar janela de manutenção e destino seguro do backup antes da escrita.

Sequência: reconfirmar identidade/mount e estado real da V01/V02 por conexão autorizada; backup e possibilidade de restauração verificados; abortar se schema/histórico divergirem ou V02 já aplicada; aplicar **apenas V02**, com `psql -X -v ON_ERROR_STOP=1 -U dashboard_user -d dashboard_db -f <copia_temporaria_de_V02_no_container>`; confirmar DDL/histórico, então bootstrap Hibernate validate e health. Não executar V01 nem roteiro com fixture legada sobre banco atual. Não usar TEST_DATABASE_URL nesse destino. Só depois validar API/proxy/conta demo e cenários E2E autorizados; limpar apenas registros criados na execução, por dependências. Reinício/rebuild não foi autorizado nem feito por esta etapa.

Riscos: DDL grava schema/histórico e pode adquirir locks; transação da V02 não substitui backup; rollback após commit não é automático nem autoriza DROP. Reinício pode causar indisponibilidade e imagem desatualizada pode divergir do código. Se houver falha importante, interromper e consultar usuário. Não iniciar `dashboard-db-1`, não remover volumes, não recriar dados demo.

Documentação PostgreSQL 16 consultada via Context7: `https://www.postgresql.org/docs/16/app-psql.html`, sobre `-f`, `ON_ERROR_STOP` e códigos de saída. Consulta não valida SQL nem disponibilidade de runtime.

## Pendências obrigatórias — atualizadas após autorização B + E2E
- V01+V02/V03, preservação legada, FK composta, mapping, concorrência e 15 integrações: **comprovados no destino descartável** (15/0/0/0; suíte 136/0/0/0).
- V02 aplicada no banco atual com backup prévio; backend recriado com código local, health 200; API real sem mocks validou CRUD/filtros/transições/erros/vínculo/isolamento (ver seção B no topo).
- **UI (pende rebuild do frontend com autorização):** filtros de período, campos Emissão/Validade, botão "Reativar" ausente para cancelado, duplo-clique com mutação pendente, viewport móvel.
- **403 leitor:** nenhuma conta `membro` existente/criável via API.
- Console/rede, acessibilidade e responsividade do fluxo real; resultado aberto em navegador disponível.
- Anomalia de status (ids 3/5) — causa não determinada, impacto restrito a dados de teste excluídos; investigar atividade concorrente se relevante.
- Fechamento das tarefas dependentes: revisão final estática sem achados acionáveis; reavaliar somente se validação de UI exigir correções.

Sem SQL executado, conexão de banco, aplicação V02, reinício backend, Docker mutável, instalação, Git ou delegação. Nenhuma alegação de cobertura global/100% ou módulo entregue.
