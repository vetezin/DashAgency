# Orçamentos Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Concluir CRUD de orçamentos com isolamento por empresa, vínculo real às parcelas de receitas e validação reproduzível.

**Architecture:** Completar pacote Spring/JPA e página Next existentes, reutilizando autenticação, DTOs e componentes do projeto. V02 aditiva cria persistência e FK composta; empresa efetiva sempre deriva do usuário autenticado. Receita recebe vínculo opcional apenas na criação, sem ciclo entre services.

**Tech Stack:** Java/Spring Boot/JPA, PostgreSQL, Next 16.2.6/React 19/TypeScript, Maven e Playwright disponíveis; sem dependências novas.

**Spec:** `docs/superpowers/specs/2026-11-11-orcamentos-design.md`

## Global Constraints
- Sem Git: não executar commit, push ou criar worktree.
- Sem instalar ou alterar dependências, package.json ou node_modules.
- V01 intocada; não alterar CORS nem proxy `/backend-api/api`.
- Preservar identidade visual, contas demo e volumes existentes.
- Preparar V02 autorizado; aplicar no banco em execução exige confirmação específica após identificar destino.
- Descrição 2–200 caracteres; valor entre 0.01 e 9999999999.99, no máximo duas casas decimais.
- Emissão obrigatória; validade opcional e não anterior à emissão; datas civis LocalDate.
- rascunho permite ativo/cancelado; ativo permite cancelado; cancelado terminal; repetir status permitido.
- Validação 422, conflito 409, ausência 404, autenticação 401 e permissão 403.
- Não prometer cobertura global nem entrega antes de testes reais.

## Review Focus
- Campo monetário com casas excedentes ou limite ultrapassado deve falhar sem arredondamento silencioso (tarefa 1).
- PUT não pode contornar transições do PATCH; campo omitido não pode reabrir cancelado (tarefa 1).
- Datas de limite e período invertido devem ter comportamento consistente, sem deslocamento de fuso (tarefas 1 e 4).
- IDs de outra empresa nunca autorizam leitura, escrita ou vínculo; empresa enviada não substitui JWT (tarefas 1–3).
- Criação concorrente de receita e exclusão de orçamento não podem produzir órfãos; edição preserva vínculo (tarefas 2–3).

## Estado inicial
- Implementação parcial existe em `backend/.../orcamento/`, `frontend/lib/orcamentos.ts` e página de orçamentos.
- Maven offline compilou antes da retomada; não equivale a teste de API/persistência.
- Desenho aprovado; nenhuma V02 aplicada e nenhum teste novo executado.

### Task 1: Contrato e regras de Orçamentos
**Files:** modificar `backend/src/main/java/com/agencia/financeiro/orcamento/{model/Orcamento.java,dto/OrcamentoRequest.java,dto/OrcamentoResponse.java,dao/OrcamentoRepository.java,service/OrcamentoService.java,controller/OrcamentoController.java}`; criar `backend/src/test/java/com/agencia/financeiro/orcamento/OrcamentoServiceTest.java` e `OrcamentoRequestTest.java`.

**Interfaces:** manter CRUD existente; acrescentar `LocalDate dataEmissao/dataValidade` ao request/response. `listar(String busca, String status, LocalDate dataInicio, LocalDate dataFim, Long empresaId)` retorna `List<OrcamentoResponse>`; parâmetro empresaId opcional só aceita empresa autenticada. Query HTTP usa `data_inicio`, `data_fim`, `empresaId`; período inclusivo por emissão. Payload mantém `descricao`, `valor_total`, `status`, acrescenta `data_emissao`, `data_validade`. Campo `empresa_id` opcional, se presente deve corresponder ao JWT; PUT nunca altera empresa. Status omitido na criação assume rascunho; na edição preserva atual; null explícito é inválido.

- [x] Escrever testes: valor 0, 0.001, 10000000000 e status null falham; 0.01 e 9999999999.99 passam; emissão null falha; validade anterior falha; validade null passa. (task-1-report.md, TDD registrado)
- [x] Executar `./mvnw.cmd -o "-Dtest=OrcamentoRequestTest,OrcamentoServiceTest" test` no backend e registrar falhas esperadas antes da implementação.
- [x] Implementar LocalDate, @Digits(integer=10,fraction=2), limites e regra de datas; manter normalização existente. Resposta monetária segue serialização decimal dos outros módulos; tipo frontend alinhado ao JSON real.
- [x] Testar e implementar transições idênticas em PUT/PATCH: rascunho→ativo/cancelado, ativo→cancelado, autorrepetição; demais retornam 409. Status omitido distinto de null no DTO, sem mudar comportamento global.
- [x] Testar e implementar filtros inclusivos, período invertido 422, JWT limitando todas as operações, empresa divergente 422 e empresa imutável. Escritas exigem editor antes de acessar dados; ID de terceiro retorna 404.
- [x] Reexecutar testes e `./mvnw.cmd -o compile -q`; atualizar caixas somente com evidência. (33 testes focais; revisão task-1-review.md aprovada)

### Task 2: V02 e integridade de persistência
**Files:** criar `backend/src/main/resources/migration/V02_CRIA_ORCAMENTOS.sql`; modificar `backend/src/main/java/com/agencia/financeiro/receita/model/Receita.java`; estender `backend/src/test/java/com/agencia/financeiro/integracao/IntegracaoBackendTest.java` seguindo seu setup real.

**Interfaces:** tabela `orcamentos` com EntidadeBase, empresa_id, descricao, valor_total NUMERIC(12,2), status, data_emissao DATE NOT NULL, data_validade DATE nullable. UNIQUE(id,empresa_id). `receitas.orcamento_id` nullable e FK `(orcamento_id,empresa_id)` para orçamentos com exclusão restrita; índice para consulta de dependências. Entidade Receita expõe `getOrcamento()/setOrcamento(Orcamento)`; registros antigos ficam null.

- [x] Inspecionar configuração real de migrations, Docker e testes sem expor segredos; identificar como executar SQL em banco isolado sem alterar volumes existentes. Não iniciar backend novo contra banco antigo enquanto faltar V02.
- [x] Adicionar teste de esquema: criar orçamento/receita na mesma empresa passa, vínculo entre empresas falha, exclusão com dependência falha e receita antiga com vínculo null permanece válida.
- [x] Executar teste e confirmar ausência de estrutura antes de escrever V02, somente em destino isolado autorizado.
- [x] Escrever V02 transacional/aditiva com checks de valor, status e datas; mapear vínculo JPA sem cascade e sem alterar V01. (revisão task-2-review.md)
- [x] Validar V01+V02 e integração no banco isolado; testar corrida exclusão/vínculo com transações separadas. (APROVADO: V01+fixture+V02+V03 exit 0 no destino descartável tmpfs; 15 integrações 0 falhas/0 erros em 14.081s; suíte completa 136/136/0/0 em 22.558s; evidência em isolated-validation-report.md e relatorio-orcamentos.md)

### Task 3: Vínculo nas receitas e exclusão 409
**Files:** modificar `backend/src/main/java/com/agencia/financeiro/receita/{dto/CadastroReceitaRequest.java,dto/ReceitaResponse.java,service/ReceitaService.java,dao/ReceitaRepository.java}` e `orcamento/service/OrcamentoService.java`; testes em `backend/src/test/java/com/agencia/financeiro/compartilhado/service/ServicosFinanceirosTest.java`, `DelegacaoModulosTest.java` e integração.

**Interfaces:** criação aceita `orcamento_id: Long` opcional positivo; resposta de receita acrescenta `orcamento_id: Long|null`. DTO de atualização não ganha campo mutável. ReceitaService consulta OrcamentoRepository diretamente por ID e empresa, evitando dependência circular. Repository de receitas expõe `boolean existsByOrcamentoIdAndEmpresaId(Long orcamentoId, Long empresaId)`.

- [x] Escrever teste de criação parcelada com orçamento: todas as parcelas recebem mesmo vínculo; sem ID permanece null; ID de terceiro/inexistente retorna 422 e não grava.
- [x] Executar testes financeiros e confirmar falha esperada; implementar validação e propagação, ajustando construtores/fixtures consumidores.
- [x] Testar edição de parcela preservando vínculo e rejeição de tentativa de troca, inclusive empresa divergente; não aceitar troca silenciosa como operação válida.
- [x] Testar e implementar DELETE 409 com receita vinculada e 204 sem vínculo. Pré-checagem melhora mensagem; FK e captura específica de DataIntegrityViolationException cobrem concorrência. Mensagem fala de receitas/parcelas, não de tabela de faturas inexistente. (revisão task-3-review.md aprovada)
- [x] Executar `./mvnw.cmd -o test` e integração; distinguir falhas preexistentes das novas. (121 aprovados, 15 integrações ignoradas sem TEST_DATABASE_URL; integração real pendente de banco autorizado)

### Task 4: Interface e cliente HTTP
**Files:** modificar `frontend/app/dashboard/orcamentos/page.tsx`, `frontend/lib/orcamentos.ts`, `frontend/components/dashboard/revenue-form.tsx`, `frontend/lib/revenues.ts`; reutilizar `frontend/lib/dates.ts` e contexto autenticado existente, sem reformular componentes globais.

**Interfaces:** `listarOrcamentos(busca='',status='all',dataInicio='',dataFim='')`, `buscarOrcamento(id:number):Promise<Orcamento>` e CRUD existente. DadosOrcamento inclui datas ISO civis; Orcamento inclui empresa/datas. ReceitaCreatePayload aceita `orcamento_id?:number`; edição não envia vínculo. Empresa mostrada somente a partir da sessão autorizada.

- [x] Preparar cenário Playwright que falhe na ausência dos campos emissão/validade/período e na possibilidade de reativar cancelado; guardar roteiro reproduzível em `docs/validacao/2026-11-11/orcamentos-e2e.md` usando MCP, sem instalar runner.
- [x] Completar formulário/tabela/filtros com Input/Select existentes, datas sem conversão UTC, valor finito/positivo dentro do limite e empresa autorizada. Formulário bloqueia validade/período invertidos; API continua validação confiável.
- [x] Limitar opções de status às transições válidas; cancelado sem botão reativar; botão de rascunho diz Ativar. Manter mensagens de erro/confirmar exclusão e impedir submissões repetidas.
- [x] Adicionar seletor opcional de orçamento no cadastro de receita; listar somente empresa corrente. Edição exibe vínculo somente leitura e preserva payload atual. (fix rolagem em telas baixas: task-4-fix-review.md ADDRESSED)
- [x] Executar `./node_modules/.bin/tsc.cmd --noEmit` e `npm.cmd run build` no frontend. (ambos exit 0, 21/21 páginas; Playwright com mocks validou campos/payloads, não E2E real)

### Task 5: Validação integrada e entrega
**Files:** atualizar `docs/validacao/2026-11-11/orcamentos-e2e.md`, relatório pertinente em `docs/validacao/2026-11-11/`, `.codex-tmp/relatorio-validacao-ahri-tech.md` e plano.

- [x] Identificar containers/banco/volume por inspeção somente leitura. Destino exato confirmado com usuário antes de aplicar migration ou reiniciar serviço: autorização B cobre V02 em `dashboard_db` (`ahri-tech-db-1`, 15433) + backend + E2E. `dashboard_postgres_data` e `dashboard_postgres_teste_data` preservados; nenhum volume removido.
- [ ] Após autorização, aplicar procedimento real do projeto e validar inicialização/DDL; sem autorização, continuar apenas validações isoladas e registrar E2E bloqueado. (em execução por ses_e3292fac2ffeV4hvetlu7Flx4h: preflight/backup, V02, backend, E2E)
- [x] Executar Playwright em `http://localhost:3000` via proxy: login demo, criar orçamento com centavos/datas, buscar, filtros de status e limites do período, editar, buscar individual, transições válidas e inválidas, exclusão 204. (executado via API real pelo proxy com sessão Bearer: validação 9/9, filtros 6/6, transições 7/7, 404/401/409/204, exclusões 204; UI bloqueada — imagem do frontend anterior ao código local, rebuild pende de autorização)
- [x] Criar receita parcelada vinculada; comprovar DELETE 409 e preservação do vínculo na edição. Com segunda empresa de teste isolada, comprovar leitura/escrita/vínculo negados e empresa imutável. (201 com 3 parcelas `orcamento_id` propagado; PUT sem campo preserva; PUT com campo 422; DELETE com vínculo 409; isolamento cross-company 404; empresa de teste criada e removida com proteção `empresa_id`)
- [ ] Inspecionar console e requisições, verificar responsividade e acessibilidade dos controles; deixar resultado aberto no navegador disponível. (BLOQUEADO: UI em execução desatualizada; pende rebuild do frontend com autorização)
- [x] Executar suíte Maven, TypeScript/build e revisão independente somente leitura do diff/arquivos da tarefa. (suíte com banco 136/0/0/0; tsc/build aprovados; final-review.md sem achados)
  - [x] Task 5 segura: Maven offline atual, 136 contabilizados/121 aprovados/15 integrações ignoradas; TEST_DATABASE_URL ausente e protegida por guarda. TypeScript atual exit 0. Build Task 4 aprovado anteriormente, não repetido após correção local de classes. Evidência: `docs/validacao/2026-11-11/relatorio-orcamentos.md`.
  - [x] Revisão final independente: aprovada, sem achados acionáveis (final-review.md); validações de banco/E2E executadas depois e consolidadas.
  - [ ] E2E de UI (rebuild do frontend + 403 leitor) — único restante deste plano.
- [x] Atualizar relatórios com comandos, resultados, contagem real e limitações. Não reutilizar 92% como medição nova, não declarar 100% global. Entregar resumo dos arquivos e bloqueios; nenhuma operação Git.
  - Task 5 parcial: relatório atual, histórico preservado em `.codex-tmp/relatorio-validacao-ahri-tech.md` e roteiro E2E atualizado. Inspeção somente leitura identificou `ahri-tech-db-1`, `dashboard_db`, `127.0.0.1:15433`, volume persistente `dashboard_postgres_teste_data`; autorização ainda não obtida. Nenhuma caixa de banco/E2E ou revisão final promovida a concluída.

## Self-review do plano
Cobertura conferida: CRUD/filtros/datas/status/empresa (1), V02 e concorrência (2), receitas/409 (3), frontend (4), testes/revisão/relatórios/conta demo (5). Assinaturas e payloads acima são contrato de execução; verificar padrões atuais antes de editar. Banco em execução permanece gate humano, não tarefa automaticamente autorizada.
