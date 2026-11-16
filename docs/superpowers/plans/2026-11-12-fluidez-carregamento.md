# Fluidez e carregamento Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox syntax.

**Goal:** page/size coordenados, modais rápidos e skeleton em toda espera de leitura de API.
**Architecture:** Reutilizar Skeleton e estados locais; tabela/formulário/cards compartilhados. Manter indicador de botão para mutações.
**Tech Stack:** Spring Boot, Next.js/React/TypeScript, Tailwind, Docker.
**Spec:** docs/superpowers/specs/2026-11-12-fluidez-carregamento-design.md

## Global Constraints
Sem dependências novas, preservar dados e identidade visual; Docker3000 somente. Sem Git/commit. page base1,size20,max100; demais contratos portugueses.

## Review Focus
- API lenta e falha: skeleton sai tanto no sucesso quanto erro, sem falsos dados/vazio.
- Combos: não permitir envio com opções ainda pendentes.
- Totais: não mostrar totais anteriores como atuais ao filtrar.
- Autenticação/tema: não vazar dados nem preferências entre usuários.
- Reduced motion/mobile: sem animação obrigatória, salto ou overflow.

### Tarefa1: Contrato page/size
Files: PaginaResponse.java, seis controllers, frontend/lib/{pagination,clients,projects,categories,revenues,expenses,orcamentos}.ts, hook, DataTable, testes.
- [x] Testes RED: seis consumidores esperam page; backend espera page/size JSON/parâmetros. Falharam conforme esperado.
- [x] Completar nomes externos, consumidores/envelopes e fixtures; não renomear variáveis internas sem necessidade.
- [x] Maven completo, node --test tests/*.test.cjs e tsc --noEmit verdes. Maven146/0falhas/15skip; frontend13/13 antes de skeleton/dashboard; tipos aprovados.

### Tarefa2: Skeletons e modais
Files: frontend/components/ui/skeleton.tsx; dashboard/{ui-states,data-table,cards,modal,form-elements,client-form,project-form,company-settings-form,preferencias-tema}.tsx; formulários receita/despesa; auth/dashboard-auth-guard.tsx; páginas financeiras.
Interfaces: reutilizar Skeleton; LoadingState existente torna-se skeleton; componentes específicos para formulário/cards quando necessário.
- [x] Inventariar chamadas API ativas e mapear cada estado de espera em registro de evidências.
- [x] Testes RED para skeleton e animação reduzida; implementar regiões reais e modal120–150ms sem blur/transition-all.
- [x] Verificar sucesso/vazio/erro, combinações carregando, totais e estados independentes; node e TypeScript.

### Tarefa3: Docker e revisão
- [x] Build backend/frontend e recriar apenas serviços afetados, sem banco/volume.
- [x] Playwright com respostas atrasadas: seis listagens, totais, combos, formulários, empresa, autenticação/tema; garantir skeleton durante pendência e remoção depois. Testar falha/reduced-motion/mobile e modal.
- [x] Revisão independente final, corrigir achados relacionados e repetir verificações necessárias.
- [x] Consolidar evidências e limitações, deixar aplicação aberta3000. Sem commit/push.
