# SDD ledger — plan: docs/superpowers/plans/2026-11-11-revisao-padronizacao.md

- Plano aprovado pelo usuário: Pode corrigir.
- Decisão aprovada: conversão explícita com @Convert; manter @Converter sem autoApply; não usar @Enumerated.
- Ruling: workspace atual sem Git; executar aqui, sem inicializar Git/worktree. Usar backups e comparações por arquivo para revisão. Sem commits disponíveis.
- Ruling: requisitos estão consolidados no plano aprovado e conversa; não existe spec separada.
- Pré-verificação: preservar JSON/rotas/valores persistidos, APIs obrigatórias e classes Tailwind. Renomeações estruturais de pacotes não fazem parte, exceto contexto autenticado.
## Pré-verificação detalhada

| Tarefas | Interface compartilhada / consistência | Resultado |
|---|---|---|
| 1 e 4 | Imports do contexto autenticado e nomes locais backend | Executar sequencialmente; tarefa 4 usa imports já atualizados. |
| 2 e 4 | Listagens consomem nomes do cliente de categorias | Renomear exportações e consumidores juntos somente após correção funcional. |
| 3 e 4 | Formulários e consumidores | Renomeação posterior preserva correções e payloads. |
| 2 e 3 | Contratos financeiros existentes | Não alterar assinaturas públicas; arquivos distintos. |
| 1 | Testes de configuração e conversão contra @Convert explícito | Consistente; não requer migração de dados. |
| 2 | Testes de filtros/status e concorrência | Consistente; reproduzir com ferramentas disponíveis, sem dependência nova. |
| 3 | Erros/inativas e validação de envio | Consistente; categoria inativa aparece, mas não é opção válida para envio. |
| 4 | Nomes internos versus contratos | Consistente; excluir tradução de APIs, valores e pacotes transversais. |
| 5 | Revisão e verificações finais | Consistente; sem Git, comparar backups por arquivo. |

- Ambiente: nenhuma porta 3000/3001/8000/8080 em escuta na verificação inicial; browser integrado disponível, sem abas.
- Ampliação arquitetural solicitada: cada módulo deve delegar regras e dados ao módulo dono. Levantamento concluído: 15 imports de repositories alheios em nove arquivos; Saúde sem service; Usuário sem service; consultas financeiras dentro de CategoriaRepository. Proposta aprovada pelo usuário (`Sim`), registrada na Task 4B e brief de arquitetura: services donos, consultas financeiras segregadas para evitar ciclos, sem repository artificial em Saúde nem novo endpoint de Usuário.
- Task 1: concluída; revisão independente aprovada em aderência e qualidade, sem achados (ses_e33b69bd2ffeO1t87Fc1xjgqUO). Relatório task1-report.md: 22 testes direcionados passaram; suíte Maven 53 passaram, 10 integração ignorados. Sem teste SQL real.
- Tasks 2 e 3: concluídas; revisão independente aprovada em aderência e qualidade, sem achados (ses_e33ae2bebffeMZ8zWLEqyq2A4O). Relatório frontend-report.md: reprodução inicial 0/6; após correção 27/27 verificações Playwright com API simulada e TypeScript aprovados. Build pendente; lint sem ESLint instalado/configurado.
- Task 4B: concluída (23 arquivos); revisão independente aprovada em aderência e qualidade, sem achados (ses_e33a7818bffen0gVxw7VPbtkU0). Maven offline clean test: 67 aprovados, 10 integrações ignoradas. Limites: agregações em SQL nativo (não JPQL), snapshot único não garantido em READ COMMITTED, locks/rollback físico não validados.
- Task 4 frontend: implementada (12 arquivos); tsc e 27/27 verificações Playwright passaram; revisão independente aprovada em aderência e qualidade, sem achados (ses_e33a7536dffeZUYqGoiJZhJz1a).
- Task 4 backend: concluída (15 arquivos editados, 3 do escopo idênticos ao backup). Maven offline `clean test`: 77 considerados, 67 aprovados, 10 integração ignorados (IntegracaoBackendTest exige TEST_DATABASE_URL). Nomes traducidos: profit→lucro, margin→margem, apiException→excecaoApi, claim→reivindicacao, number→numero, lambdas session/auth/resource→sessao/autorizacao/recurso. Preservados: .claim(...), claims user_id/company_id, @JsonProperty profit_total/profit_margin, rotas /api/auth/*, @Value access-token-expire-minutes, AccessDeniedException.
- Task 5: revisão global final em execução (ses_e33956202ffeyI2I3U3Bhslxw4) contra backups das quatro etapas.
- Task 5: build frontend aprovado (`npm.cmd run build`, 21 páginas geradas), TypeScript explícito final aprovado (`tsc --noEmit --incremental false`). Tentativa de servidor produção em 3001 falhou EADDRINUSE; serviço já acessível pelo navegador, apesar de Get-NetTCPConnection não mostrar listener no contexto shell. Não encerrar processos desconhecidos. Três baterias Playwright reexecutadas pelo coordenador: 27/27 aprovadas no serviço disponível; navegação mobile Orçamentos/Serviços aprovada. Verificação inicial por isVisible inadequada para elemento traduzido fora da viewport; conferência correta do aside após transição confirmou right=0 e menu fechado, sem mudança necessária; não afirmar que essa URL corresponde ao servidor produção iniciado.
- Task 4: minor (deferred): `isOpen`/`onClose` de `components/dashboard/modal.tsx` e `getIcon` local de `app/dashboard/configuracoes/page.tsx` seguem em inglês — fora do escopo aprovado (sidebar e formulários) e sem contrato externo. Avaliado na revisão global final.
- Task 4: minor (deferred): Recharts 2.15.0 emite aviso de depreciação na instalação; atualização fora do escopo.
- Usuário autorizou instalação somente das dependências frontend já declaradas. `npm.cmd install --no-audit --no-fund` concluído: 250 pacotes instalados. Criado frontend/package-lock.json. Aviso de depreciação do Recharts 2.15.0; atualização de versão fora do escopo, não realizada.
- Documentação React consultada via Context7: cleanup do efeito deve invalidar respostas assíncronas antigas, inclusive publicações de erro/carregamento.
- Verificação de ambiente frontend: `npm.cmd run dev -- --port 3001` falhou: `next` não reconhecido. Existe node_modules, mas executável não disponível. Não instalar dependências sem autorização; investigar alternativa já instalada e registrar limite de navegador se persistir.
