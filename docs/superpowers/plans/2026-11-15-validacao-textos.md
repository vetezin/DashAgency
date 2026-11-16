# Validação e textos Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Padronizar erros de campos e corrigir textos visíveis em todo frontend.
**Architecture:** Reutilizar form-elements e validadores existentes, compartilhando validação e foco sem dependências novas.
**Tech Stack:** React, Next.js, TypeScript, Node test e Playwright.
**Spec:** docs/superpowers/specs/2026-11-15-validacao-textos-design.md

## Global Constraints
- Preservar rotas, contratos, regras e trabalho paralelo; não alterar backend/banco.
- Campo vazio obrigatório: `Campo obrigatório`; foco no primeiro inválido.
- Sem bibliotecas novas; manter layout, dados preenchidos e acessibilidade.

## Review Focus
- Campos condicionais/desabilitados não podem impedir envio indevidamente.
- Espaços em branco não cumprem obrigação de texto.
- Erros específicos não podem ser substituídos por erro genérico de ausência.
- Modais devem conservar foco e permitir alcançar inválido.
- Correções linguísticas não podem mudar enums, chaves ou URLs.

## Tarefas
- [ ] 1. Inventariar formulários/páginas e validar linha de base. Localizar validações específicas, componentes e testes.
- [ ] 2. Escrever testes falhando para campos obrigatórios, valores inválidos e foco; implementar padrão compartilhado em frontend/components/dashboard/form-elements.tsx e helper se necessário. Executar testes.
- [ ] 3. Integrar formulários de clientes, projetos, receitas, despesas, empresa, autenticação, agenda, serviços, categorias, orçamentos e administração. Validar campos condicionais e envios duplicados sem remover regras atuais.
- [ ] 4. Revisar textos visíveis em frontend/app, frontend/components e frontend/lib. Preservar nomes técnicos; executar suíte e TypeScript.
- [ ] 5. Rebuild frontend Docker e percorrer páginas com Playwright desktop/mobile. Cobrir vazio, parcial, correção, falha de API e sucesso interceptado. Revisão independente e documentação de limites.

Execução inline com apoio paralelo apenas em arquivos independentes. Sem Git disponível: não commitar.
