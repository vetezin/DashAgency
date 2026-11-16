# Aprovação direta Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Cadastro simplificado e aprovação atômica que cria projeto.
**Architecture:** Reutilizar Next/React e Spring/JPA. Endpoint único com lock/transação; frontend em dois diálogos antes da mutação. Sem migration prevista.
**Tech Stack:** Next 16, React, Java21, Spring Boot, PostgreSQL16.
**Spec:** docs/superpowers/specs/2026-11-15-aprovacao-direta-design.md

## Global Constraints
Preservar empresas, históricos, snapshots e financeiros. Sem dependências novas. Docker existente ahri-tech portas3000/8000; não criar ambiente alternativo. Diretório sem Git.

## Review Focus
- Falha de snapshot não pode aprovar orçamento.
- Duplo envio/concorrência não duplica projeto.
- Revisão de aprovado histórico não pode renegociar valores.
- Data local não pode virar dia anterior por UTC.
- Serviço histórico não deve ser reescrito por mudança no catálogo.

### Task 1: Backend
Arquivos: OrcamentoService/Controller, novo DTO aprovacao; testes orcamento e integração.
Interface: POST /api/orcamentos/{id}/aprovar, corpo {nome,descricao,valor_final}, retorna ProjetoResponse. Permissões de aprovar editor; preservar capacidade de membro converter aprovados antigos sem ampliar aprovação. Endpoint conversão antigo mantido compatível.
- [ ] Testes falhando para pendente aprovado+projeto, duplicidade, valor, tenant e rollback.
- [ ] Implementar aprovação+conversão numa transação com lock; aprovado histórico mantém valor imutável.
- [ ] Maven offline testes e regressões.

### Task 2: Frontend
Arquivos: page orçamento, editor serviços, lib/orcamentos e testes relacionados. Usar endpoint Task1.
- [ ] Testes falhando: cliente topo, sem empresa, data hoje, quantidade única editável, dois diálogos, valores somente revisão, envio único.
- [ ] Implementar layout e fluxo aprovados, nome120, mensagens e tratamento falha/retry.
- [ ] node --test tests/*.test.cjs e npx tsc --noEmit.

### Task 3: Integração e publicação
- [ ] Revisão independente dos arquivos alterados; corrigir achados.
- [ ] Reconstruir Docker existente backend/frontend; verificar inicialização.
- [ ] Playwright em3000: cadastro, quantidade, revisão, confirmação, projeto e Ver projeto; console.
- [ ] Relatório chat com validações reais. Sem commit por ausência Git.
