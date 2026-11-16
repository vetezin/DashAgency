# Superadmin Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Status:** usuário aprovou início e três regras em 12/11/2026: conta dedicada sem promoção automática, MFA antes de produção; prazo obrigatório em novas ativações preservando nulos legados; bloqueio de negócio inclusive GET com contexto/situação/preferências mantidos. Execução paralela limitada a arquivos próprios; integração e testes compartilhados seriais. DDL/provisionamento exigem autorização específica. Nenhuma implementação concluída ainda.

**Goal:** administrar empresas/assinaturas com permissão global separada, auditoria transacional e bloqueio backend sem acesso financeiro entre tenants.

**Architecture:** módulo `administracao` separado dos módulos de negócio; autorização global consultada por requisição. Cadeia de segurança classifica rotas e exige assinatura para negócio. Configurações integra componentes próprios de administração sem substituir configurações da empresa.

**Tech Stack:** Java 21, Spring Boot 3.5.16, Spring Security 6.5 (família; resolução exata pendente), JPA, PostgreSQL 16, Next.js 16/TypeScript, componentes existentes; sem dependências novas.

**Spec:** `docs/superpowers/specs/2026-11-12-superadmin-design.md`.

## Global Constraints

- Mesmo login e mesma aplicação; Administração da plataforma dentro de Configurações, subseções Empresas/Assinaturas/Auditoria.
- Permissão global separada de proprietário/administrador/membro; backend autoriza cada endpoint.
- Nenhum acesso financeiro automático entre tenants.
- Ativação/suspensão/reativação/validade exigem motivo, confirmação e auditoria transacional.
- Sem pagamentos, troca de plano, impersonação, exclusão de empresas ou promoção implícita de conta.
- Não aplicar DDL, tocar auth em produção, instalar dependências, alterar Docker ou provisionar sem autorização específica.
- Serviços/Orçamentos/V04 pertencem à outra frente; migração V05 apenas reservada, confirmar depois da V04.
- Sem Git atualmente; não inicializar nem simular commits. Se Git existir na execução futura, verificar estado e isolar arquivos antes de qualquer commit.

## Review Focus

- Token ainda válido após revogação: próxima requisição administrativa negada, sem depender de logout/expiração (T2/T4).
- Conta global com tenant suspenso: acessa administração/contexto, não recebe bypass financeiro (T4/T5).
- Vencimento no instante limite/null legado: mesmo resultado em contexto e autorização, conforme decisão aprovada (T3/T4).
- Versão antiga e repetição por perda de resposta: 409 sem duplicar evento ou sobrescrever mudança (T3).
- Alias legado, GET e rota nova não classificada: nenhuma brecha de assinatura/tenant; fallback fechado (T4/T6).

## Aprovação e coordenação antes de executar

- [ ] Resolver decisões 1–3 do design e registrar respostas sem inferir aprovadas.
- [ ] Aprovar design e este plano; validar política de início/expiração/nulos, transições e retenção/acesso da auditoria antes de produção.
- [ ] Confirmar dono da integração e janela serial. Não executar Maven, build frontend, migrações ou testes enquanto Serviços usar ambiente compartilhado.
- [ ] Revalidar CodeGraph/fontes e arquivos existentes: este plano é snapshot de investigação, não licença para sobrescrever trabalho concorrente.

### T1 — Esquema e persistência administrativa (gate serial de migração)

**Files — criar somente após aprovação:**
- `backend/src/main/resources/migration/V05_ADMINISTRACAO_PLATAFORMA.sql` (nome/versão condicionais ao inventário pós-V04).
- `backend/src/main/java/com/agencia/financeiro/administracao/model/ConcessaoPlataforma.java`
- `backend/src/main/java/com/agencia/financeiro/administracao/model/AuditoriaPlataforma.java`
- `backend/src/main/java/com/agencia/financeiro/administracao/dao/ConcessaoPlataformaRepository.java`
- `backend/src/main/java/com/agencia/financeiro/administracao/dao/AuditoriaPlataformaRepository.java`
- `backend/src/test/java/com/agencia/financeiro/administracao/MigracaoAdministracaoTest.java`

**Modificar:** `assinatura/model/Assinatura.java`, `assinatura/enums/StatusAssinatura.java` sob prefixo Java acima: versão e SUSPENSA. Não alterar V01/V04.

**Interfaces:** concessão única por usuário; auditoria com ator usuário OU operacional e alvos coerentes; `buscarAtivaPorUsuarioId(Long usuarioId)` retorna Optional<ConcessaoPlataforma>; enum externo suspenso e persistido suspensa; versão Long no modelo.

- [ ] Escrever teste PostgreSQL isolado de sequência V01–V04–V05: sem concessão seed, perfil default inalterado, status suspensa válido, FK restritiva de auditoria, versões existentes zero; repetir versão falha sem aplicar DDL parcial/histórico duplicado.
- [ ] Na janela serial, executar teste e confirmar falha esperada por esquema ausente, não falha de credenciais.
- [ ] Criar SQL transacional com histórico próprio e entidades/repositories mínimos conforme esquema do design. Não aplicar no volume compartilhado nem produção.
- [ ] Executar teste sobre banco descartável explicitamente autorizado; verificar constraints e rollback de SQL inválido. Confirmar compatibilidade JPA com esquema existente.

### T2 — Permissão global e ciclo operacional seguro

**Criar sob prefixo Java:**
- `administracao/service/AutorizacaoPlataformaService.java`
- `administracao/service/ConcessaoPlataformaService.java`
- `backend/src/test/java/com/agencia/financeiro/administracao/AutorizacaoPlataformaTest.java`

**Modificar:** `autenticacao/service/AutenticacaoService.java`, `autenticacao/dto/UsuarioAtualResponse.java`. TokenJwtService e PerfilUsuario devem permanecer sem privilégio global; só alterar se teste demonstrar necessidade aprovada.

**Interfaces:** `AutorizacaoPlataformaService.exigirSuperadmin(): UsuarioAutenticado`; `possuiSuperadmin(Long usuarioId): boolean`; `ConcessaoPlataformaService.conceder(Long usuarioAlvoId, String atorOperacional, String motivo)` e `revogar(...)`: uso operacional restrito, não REST, transação com auditoria. Contexto externo `permissoes_plataforma: string[]` contendo superadmin ou vazio.

- [ ] Escrever testes: perfis comuns sem capacidade; input público com campo global não promove; JWT com claim forjada não promove; concessão/revogação auditadas e motivo obrigatório; falha de auditoria reverte concessão; chamada com token prévio perde capacidade na próxima requisição.
- [ ] Executar falha esperada na janela serial.
- [ ] Implementar consulta viva e autorização, sem seed/endpoint público. Coordenar lock da concessão entre comandos administrativos e revogação. Não conceder conta durante teste fora de fixture descartável.
- [ ] Adicionar campo ao contexto sem mudar perfil/empresa/assinatura atuais; atualizar construtores/testes consumidores identificados por CodeGraph.
- [ ] Executar testes e conferir nenhum privilégio em cadastro comum. Procedimento real de provisionamento só após identidade/MFA aprovados; não tratar esses serviços como canal operacional pronto por si só.

### T3 — Consultas, comandos de assinatura e auditoria

**Criar sob prefixo Java:**
- `administracao/controller/AdministracaoEmpresaController.java`
- `administracao/controller/AdministracaoAssinaturaController.java`
- `administracao/controller/AdministracaoAuditoriaController.java`
- `administracao/service/AdministracaoConsultaService.java`
- `administracao/service/AdministracaoAssinaturaService.java`
- `administracao/dto/EmpresaAdministrativaResponse.java`
- `administracao/dto/AssinaturaAdministrativaResponse.java`
- `administracao/dto/AuditoriaPlataformaResponse.java`
- `administracao/dto/AcaoAssinaturaRequest.java`
- `administracao/dto/ValidadeAssinaturaRequest.java`
- `administracao/dao/AdministracaoConsultaRepository.java` (projeções paginadas mínimas).
- `backend/src/test/java/com/agencia/financeiro/administracao/AdministracaoAssinaturaTest.java`
- `backend/src/test/java/com/agencia/financeiro/administracao/AdministracaoConsultaTest.java`

**Modificar:** `assinatura/dao/AssinaturaRepository.java` para carregar alvo com controle concorrente; `assinatura/service/AssinaturaService.java` para relógio compartilhado e regra aprovada. Não alterar plano/empresa indiretamente.

**Interfaces:** consultas/endpoints exatamente na seção Contratos do design; `ativar(Long id, ValidadeAssinaturaRequest)`, `suspender(Long id, AcaoAssinaturaRequest)`, `reativar(Long id, ValidadeAssinaturaRequest)`, `alterarValidade(Long id, ValidadeAssinaturaRequest)` retornam AssinaturaAdministrativaResponse com versão e auditoria_id. **[Decisão T3 — 12/11/2026] ValidadeAssinaturaRequest contém somente motivo, versao e expira_em; `sem_validade` não existe nesta política e nenhum novo `expira_em` nulo é criado.** Suspensão exige só motivo/versão. Paginação externa usa página 1, limite 100 proposto, campos atuais do projeto.

- [ ] Escrever testes para cada transição do design, CANCELADA/AVALIACAO não restauráveis, motivo branco, versão obsoleta, repetição, datas inválidas/nulos, igualdade temporal conforme decisão 2; relógio fixo evita flutuação.
- [ ] Escrever testes de autorização em cada endpoint, anonimato 401, comum 403 antes de procurar alvo, superadmin lê metadados sem finanças, paginação/filtros/ordem estáveis.
- [ ] Executar falhas esperadas; implementar transação com alvo e concessão validados, auditoria síncrona na mesma transação. Antes/depois por allowlist, nunca entidade serializada.
- [ ] Testar duas transações concorrentes: uma alteração vence, outra 409, exatamente um evento; falha forçada do INSERT de auditoria mantém assinatura/versão inalteradas.
- [ ] Executar testes unitários e PostgreSQL isolado na janela serial. Registrar ausência de efeitos em empresa/plano/usuários/finanças.

### T4 — Bloqueio backend, erros e sessões abertas (integração serial)

**Criar:**
- `backend/src/main/java/com/agencia/financeiro/autenticacao/seguranca/AutorizadorAcessoEmpresa.java`
- `backend/src/test/java/com/agencia/financeiro/administracao/PoliticaAcessoIntegracaoTest.java`

**Modificar sob prefixo Java:** `autenticacao/configuracao/ConfiguracaoSeguranca.java`, `compartilhado/exception/ExcecaoApi.java`, `compartilhado/exception/TratadorExcecoesApi.java`, `assinatura/service/AssinaturaService.java`.
**Teste compartilhado:** `backend/src/test/java/com/agencia/financeiro/integracao/IntegracaoBackendTest.java`; somente após liberar coordenação com Serviços.

**Interfaces:** AuthorizationManager de requisição autentica contexto antes de avaliar assinatura; erro JSON mantém detalhe e inclui codigo; códigos `ASSINATURA_BLOQUEADA` e `PERMISSAO_PLATAFORMA_NEGADA`. Matriz rota/método/alias do relatório; regra temporal única, sem cache entre requisições.

- [ ] Criar testes HTTP da matriz público/contexto/admin/negócio, incluindo aliases e todos os métodos atualmente mapeados; rotas desconhecidas negadas. Revalidar `/api/servicos` e orçamentos no inventário pós-Serviços sem editar seus arquivos.
- [ ] Testar suspensão e revogação com JWT anterior; acesso admin independente da assinatura do tenant, mas sem bypass de finanças/empresa alvo. Testar DB indisponível não libera nem devolve falso 401.
- [ ] Executar falhas esperadas; implementar política central com matchers ordenados e fallback fechado. Conservar regras editor/proprietário e tenant nos serviços existentes.
- [ ] Atualizar fixtures de negócio existentes para assinatura ativa explícita; manter cadastro inicial pendente e testes separados para bloqueio. Não “corrigir” testes liberando cadastro por default.
- [ ] Executar suíte e integração isolada na janela serial. Verificar respostas dos filtros e do advice MVC com mesmo envelope; testes não podem considerar integração ausente como sucesso se TEST_DATABASE_URL não foi definido.

### T5 — Configurações, contexto e experiência de bloqueio

**Criar:**
- `frontend/components/dashboard/platform-administration.tsx`
- `frontend/components/dashboard/platform-companies.tsx`
- `frontend/components/dashboard/platform-subscriptions.tsx`
- `frontend/components/dashboard/platform-audit.tsx`
- `frontend/lib/platform-administration.ts`
- `frontend/lib/auth-types.ts`
- `frontend/tests/platform-administration.test.cjs`

**Modificar (gate serial dos arquivos compartilhados):**
- `frontend/app/dashboard/configuracoes/page.tsx`
- `frontend/components/auth/dashboard-auth-guard.tsx`
- `frontend/app/login/page.tsx`
- `frontend/lib/api.ts`

**Interfaces:** tipos DTO compatíveis com T2/T3, apiRequest preserva codigo opcional no ApiError sem quebrar chamadas atuais; useUsuarioAtual informa permissões/estado e revalidação. Guard não dispara children de negócio quando bloqueado. Revalidar `frontend/components/dashboard/layout.tsx` via CodeGraph antes de executar: se houver consulta global de finanças, impedir disparo em shell bloqueado com alteração mínima acordada; não assumir que ocultar páginas basta.

- [ ] Escrever testes de contrato: seção global ausente para proprietário/admin/membro, aparece só com contexto válido; esconder após 403 de privilégio; 401 limpa sessão, 403 assinatura não limpa token; requests usam rotas/campos/paginação do design.
- [ ] Executar falha esperada na janela serial; implementar novos componentes isolados com reutilização de ContentCard/DataTable/Button/Input/Select/Textarea/LoadingState/InfoRow.
- [ ] Integrar seção/subseções sem remover configurações existentes; compartilhar tipo do usuário em login/guard, tratar código de erro e recarregar contexto ao foco/navegação administrativa.
- [ ] Implementar confirmação com empresa, efeito, motivo e validade explícita; foco/labels/feedback acessíveis; conflito não repete automaticamente comando. Não permitir implicitamente null/sem prazo.
- [ ] Executar testes frontend e checagem TypeScript/build conforme scripts reais do package.json, inspecionados na execução; não inventar script de lint existente.

### T6 — Aceitação serial e operação

**Arquivos:** revisar todos os da frente; atualizar os três documentos desta frente com evidências. Procedimentos operacionais definitivos podem exigir documento adicional: pedir autorização de path, pois nesta execução apenas três paths foram liberados.

- [ ] Executar `mvn test` em backend apenas na janela coordenada; integração PostgreSQL separada com TEST_DATABASE_URL apontando banco descartável validado, nunca URL de produção. Confirmar testes não pulados.
- [ ] Executar testes/build frontend por scripts existentes; não executar em paralelo a Serviços nem rebuild Docker indiscriminado.
- [ ] Playwright: percorrer perfis comuns, global, token antigo revogado, assinatura suspensa/vencida, comandos/motivo/confirmação, concorrência/409, falha de auditoria, navegação por teclado e console. Usar fixtures autorizadas; API/backend é autoridade, não só ocultação UI.
- [ ] Regressão de Serviços/Orçamentos após merge serial: negócio ativo funciona; pendente/suspenso bloqueia inclusive aliases, sem editar contratos dessas frentes desnecessariamente.
- [ ] Revisão independente de segurança antes de uso em produção: isolamento, mass assignment, enum/checks, lock order, MFA real, ausência de concessão automática e documentação de concessão/revogação/recuperação/retencão.
- [ ] Somente com autorização específica executar migração/provisionamento real. Aprovar ambiente, backup, inventário, concessão exata e recuperação. Não substituir esses gates por aprovação genérica do plano.

## Paralelismo permitido e gates

Agora: somente estes documentos, concluídos como proposta. Após aprovação futura: novos arquivos `administracao/**` e novos componentes podem ser desenvolvidos por dono exclusivo, sem builds/DDL e sem alterar arquivos de Serviços. T1 requer schema aprovado e gate serial; T2/T3 dependem T1, T4 depende T2/T3; T5 pode preparar UI em arquivos novos contra contratos aprovados, mas integração depende T2–T4. Toda mudança em segurança/contexto/guard/api/tests compartilhados fica serial. T6 exige frentes estabilizadas.

## Auto-revisão documental

Cobertura: identidade/T2, esquema/T1, consultas+ações+auditoria/T3, bloqueio+aliases+sessões/T4, UI/T5, integração/operação/T6. Três decisões humanas continuam abertas; requests finais de validade e critérios temporais dependem delas. Portanto plano não é executável sem revisão após respostas. Nenhum checkbox de implementação/teste marcado. Sem commit/build/teste nesta execução.
