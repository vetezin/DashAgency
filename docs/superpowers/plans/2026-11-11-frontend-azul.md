# Frontend azul Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Aplicar direção visual aprovada e disponibilizar stack para teste local se runtime permitir.
**Architecture:** Reusar fontes/componentes atuais. TailAdmin orienta identidade, Mosaic apenas inspiração de composição, Flowbite organização operacional. Sem copiar código externo ou instalar dependências.
**Tech Stack:** Next.js 16, React, Tailwind 4, Java 21, PostgreSQL16, Compose.
**Spec:** Direção aprovada na conversa: azul #2563EB, sidebar #0F1D3A, fundo #F4F7FC, cards brancos raio ~16px, sombras suaves, transições 160–220ms, redução movimento; preservar funcionalidades e não fabricar indicadores.

## Global Constraints
Sem Git; preservar alterações anteriores com backups. Sem dependências novas, backend funcional novo, dados fictícios ou cópia de templates. Não apagar volumes. Migrations somente explícitas e após inventário de compatibilidade.

## Review Focus
- Mobile: menu acessível por teclado, sem overflow horizontal.
- Estados vazios: sem métricas inventadas ou gráficos demonstrativos passando por reais.
- CRUD: manter busca, filtros, validações, permissões e ações existentes.
- Movimento: prefers-reduced-motion e foco visível preservados.
- Runtime: não afirmar pronto sem DB, API e frontend reais saudáveis.

### Task 1: Identidade e composição
- [ ] Inspecionar globals, sidebar, header, layout, painel, componentes compartilhados e CRUDs; backup antes de editar.
- [ ] Aplicar tokens e acabamento compartilhados, sidebar navy, header sem controles fictícios, painel composto com estados honestos e links úteis; tabelas/forms consistentes sem mudar contratos.
- [ ] Executar TypeScript e build; conferir desktop/mobile, foco e redução de movimento por navegador quando disponível.

### Task 2: Runtime e revisão
- [ ] Inspecionar engine/containers/volumes e arquivos Docker sem ler segredos.
- [ ] Se engine disponível e banco compatível, subir stack Compose preservando dados. Banco vazio: aplicar V01 explicitamente. Banco legado: parar e pedir decisão.
- [ ] Revisão independente, corrigir achados relacionados e repetir verificações.
- [ ] Validar fluxo real e abrir frontend no navegador OpenCode; informar URLs e bloqueios reais.

Execução autorizada explicitamente pelo usuário; manter método por subagente já usado. Não aguardar nova aprovação de processo.

## Resultado da execução
Identidade implementada em 10 arquivos; revisão independente concluída e P2 do resize corrigido. TypeScript e build Docker passaram. Stack ahri-tech em execução; Playwright validou cadastro/login, criação/listagem/status de cliente e geometria mobile/desktop. Navegador OpenCode aberto. Evidências: `.codex-tmp/validacao-local-ahri-tech.md`. Aprovação estética humana, demais CRUDs e redução de movimento emulada permanecem pendentes; dependências vulneráveis preexistentes sem atualização.
