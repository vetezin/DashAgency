# Docker centralizado Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Centralizar Docker sem duplicar fontes e permitir uso pelo IntelliJ.
**Architecture:** Compose em docker/ referencia backend/ e frontend/ como contextos. Modos container completo, desenvolvimento frontend e backend local compartilham configuração documentada.
**Tech Stack:** Docker Compose, PostgreSQL 16, Java 21, Next.js 16.
**Spec:** docs/superpowers/specs/2026-11-11-docker-centralizado-design.md

## Global Constraints
Sem alterar dados reais/apagar volumes/instalar dependências. Sem Git disponível. Debug somente loopback. Não duplicar SQL nem fontes. Preservar volumes existentes e registrar impedimento se engine indisponível.

## Review Focus
- Mudança de diretório não deve selecionar outro volume inadvertidamente: conferir nome efetivo de projeto.
- Segredos/artefatos não entram nos contextos: conferir dockerignore.
- Proxy de produção deve apontar backend no build: conferir build arg e rewrite.
- Backend local não concorre por porta com container: modo dedicado e instruções.
- Debug JDWP não deve ficar público: binding 127.0.0.1.

### Task 1: Infraestrutura centralizada
**Files:** docker/compose.yml, docker/compose.dev.yml, docker/compose.debug.yml, docker/backend/Dockerfile, docker/frontend/Dockerfile, docker/frontend/Dockerfile.dev, docker/.env.example, docker/banco/README.md, backend/.dockerignore, frontend/.dockerignore; arquivos antigos equivalentes devem ser substituídos/removidos somente após comparar conteúdo e referências.
**Interfaces:** contextos ../backend e ../frontend; frontend usa http://backend:8000; banco db:5432. Externamente dev 3001/8001/5433. Preservar identidade de volumes, sem criar volumes novos silenciosamente.
- [ ] Inspecionar instruções locais, arquivos existentes, estado Git e engine; não acessar segredos.
- [ ] Definir checagens Compose sem imprimir segredo real e executar para registrar situação inicial.
- [ ] Centralizar arquivos existentes; corrigir proxy build e exclusão de segredos; adicionar modo backend local e debug loopback sem novas dependências.
- [ ] Validar Compose com valores sintéticos, contextos, mounts, volumes, portas e Dockerfiles. Se engine disponível, inventariar recursos antes de qualquer up; não conectar banco antigo à aplicação sem certeza de compatibilidade.

### Task 2: IntelliJ e revisão
**Files:** docker/README.md, README.md, backend/README.md; configuração compartilhada de debug somente se caminho de projeto puder ser inequívoco.
**Interfaces:** documentação consome comandos canônicos docker/compose*.yml; fontes permanecem originais.
- [ ] Documentar stack completa, hot reload, backend IntelliJ com DB Docker e debug backend container, variáveis e segurança.
- [ ] Atualizar referências antigas; manter histórico claramente identificado.
- [ ] Revisão independente do diff, corrigir achados relevantes e repetir checagens.
- [ ] Registrar resultados reais e limitações. Sem commit enquanto workspace não for Git.

## Execução
Método solicitado previamente pelo usuário: subagente. Desenho e execução autorizados na conversa. Não pedir nova escolha de método.
