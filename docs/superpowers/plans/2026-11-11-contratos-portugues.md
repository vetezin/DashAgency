# Contratos em português — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Track checkboxes.

**Goal:** API portuguesa, listagens paginadas e navegação medida, sem quebrar consumidores internos.
**Architecture:** Atualizar contratos e consumidores de forma coordenada. Paginar nos repositórios, mapear respostas num envelope próprio e preservar isolamento por empresa. Traduzir domínio na fronteira sem migração destrutiva.
**Tech Stack:** Java/Spring Boot, PostgreSQL, Next.js/React/TypeScript, Docker.
**Spec:** docs/superpowers/specs/2026-11-11-contratos-portugues-design.md
**Mapeamento consolidado:** docs/superpowers/specs/2026-11-11-mapeamento-ajustes-sistema.md
**Execução autorizada:** usuário autorizou iniciar após ajuste/consolidação do mapeamento. Executar nesta sessão, com revisão independente ao final.

## Global Constraints
- Português snake_case nos contratos; id, email e status mantidos.
- pagina base 1; tamanho padrão 20, máximo 100.
- Envelope: itens, pagina, tamanho, total_itens, total_paginas.
- Nenhuma alteração destrutiva de banco; preservar autorização e dados.
- Validar aplicação somente Docker localhost:3000; não usar 3001.
- Não instalar dependências. Sem Git disponível, não criar commit.

## Review Focus
- Combos não podem perder registros fora da primeira página.
- Totais financeiros não podem refletir só página atual.
- Filtros e exclusão do último item precisam manter página coerente.
- Sessões antigas em localStorage devem migrar ou pedir novo login com segurança.
- Tradução de perfis/status não pode conceder permissões nem romper persistência.

### Tarefa 1: Inventário verificável e baseline
**Files:** frontend/lib/*.ts; frontend/app/login/page.tsx; frontend/app/cadastro/page.tsx; backend/src/main/java/com/agencia/financeiro/*/dto/*.java; backend/src/main/java/com/agencia/financeiro/*/controller/*.java.
**Interfaces:** produz mapa completo de rotas, campos, status, autenticação, relatórios, exportações e consumidores; não modificar cópias históricas em .superpowers.
- [ ] Inventariar contratos ativos e consumidores via CodeGraph, distinguindo aliases e APIs externas.
- [x] Registrar navegação/API no Docker: duração, tamanho e chamadas por tela (Dashboard, Clientes, Projetos, Receitas, Despesas, Categorias, Orçamentos, Configurações). Evidências em 2026-11-11-baseline-carregamento.md; amostra pequena, não percentis de produção.
- [x] Registrar evidência vermelha do header: lado direito da lateral diferente do lado esquerdo do header em desktop aberto/recolhido.

### Tarefa 2: Corrigir alinhamento compartilhado
**Files:** frontend/components/dashboard/layout.tsx; frontend/components/dashboard/sidebar.tsx.
**Interfaces:** lateral participa do flex no desktop, conteúdo flexível sem reserva fixa.
- [x] Completar mudança parcial removendo lg:pl-72 do conteúdo; manter lateral sticky e shrink-0 somente desktop.
- [x] Remover bloco da logo FA no cabeçalho da lateral; preservar nome/empresa, tema e controles de expandir/recolher e fechar no mobile. Validar ausência da logo nos três estados.
- [x] Executar TypeScript e validar no Docker: bordas coincidem em 240px/72px; mobile overlay não ocupa espaço; navegação entre duas páginas preserva alinhamento.

### Tarefa 3: Contratos portugueses coordenados
**Files:** DTOs/controllers/enums ativos em backend/src/main/java/com/agencia/financeiro; frontend/lib/*.ts; consumidores em frontend/app e frontend/components; testes correspondentes em backend/src/test/java.
**Interfaces:** nomes portugueses de entrada e saída, valores portugueses de domínio; aliases legados de entrada opcionais onde já existentes.
- [ ] Escrever testes de serialização/desserialização para cada família de DTO; garantir nome/empresa_id/ativo/criado_em e ausência de name/company_id/is_active/created_at nas respostas correspondentes. **Parcial:** testes de contrato e HTTP reais disponíveis; cobertura unitária individual de todas famílias ainda não concluída.
- [x] Executar testes e confirmar falha antes de alterar contratos. backend-red.log e backend-red-saude.log.
- [x] Alterar DTOs, filtros e enums com mapeamento seguro de armazenamento. Cobrir autenticação, empresa, usuário, financeiro, dashboard e mensagens de erro.
- [x] Atualizar tipos, payloads, filtros, rotas e leitura da sessão em todos consumidores frontend. Sessão antiga incompatível deve exigir login, nunca manter autorização presumida.
- [x] Testar status/perfis legados persistidos e negação de acesso entre empresas. Confirmar testes verdes e TypeScript sem erros. Testes de conversores/autorização e integração HTTP entre empresas; não equivale a todas combinações de perfis.

### Tarefa 4: Paginação backend e frontend
**Files:** controllers/services/repositories de cliente, projeto, categoria, receita, despesa, orcamento; novo backend/src/main/java/com/agencia/financeiro/compartilhado/dto/PaginaResponse.java; frontend/components/dashboard/data-table.tsx; frontend/lib/*.ts; páginas/formulários consumidores.
**Interfaces:** PaginaResponse<T>(itens,pagina,tamanho,total_itens,total_paginas), pagina base 1. Inputs negativos/zero e tamanho >100 retornam erro português; padrão 20. Ordenação determinística por ordenação atual mais id.
- [x] Testar páginas 1/2, vazio, fora do intervalo, tamanho inválido, filtros antes do limite e isolamento por empresa.
- [x] Confirmar testes vermelhos; adicionar paginação SQL via mecanismo já disponível no projeto, nunca recortar lista completa em memória. SQL observado nas seis listagens em sql-audit.log.
- [x] Adaptar APIs frontend e tabelas com anterior/próxima, contagem e reset ao alterar filtro.
- [x] Adaptar combos para busca/carregamento paginado; testar seleção de registro além dos 20 primeiros.
- [x] Testar exclusão do último item na última página e totais financeiros independentes da página.

### Tarefa 5: Otimizações comprovadas
**Files:** frontend/app/dashboard/clientes/page.tsx e demais consumidores identificados pela baseline; frontend/lib/api.ts se necessário.
**Interfaces:** primeira consulta imediata; debounce apenas para busca digitada; nenhuma resposta obsoleta sobrescreve filtro atual.
- [x] Reproduzir atraso artificial inicial e chamadas duplicadas antes de alterar.
- [x] Retirar espera inicial onde comprovada, preservar debounce de busca e cancelar/ignorar respostas obsoletas.
- [x] Corrigir apenas gargalos medidos; não introduzir cache global sem necessidade e isolamento explícito por usuário/empresa.
- [x] Comparar medições anteriores/posteriores e registrar resultados reais, sem garantia arbitrária de latência. Início da consulta287–310ms antes,23–31ms depois; amostra local.

### Tarefa 6: Revisão e implantação
**Files:** documentação deste plano, testes existentes e relatórios de validação.
- [x] Executar Maven offline completo, registrar exit code e contagem; executar frontend/node_modules/.bin/tsc.cmd --noEmit. Exit0;145 testes,15 ignorados; TypeScript exit0; frontend13/13.
- [x] Revisão independente de segurança, contratos, totais, combos e paginação; resolver achados relevantes. P2 corrigido com RED/GREEN e Playwright na imagem final.
- [x] Construir backend/frontend com docker compose --env-file docker/.env -f docker/compose.yml -f docker/compose.teste.yml build backend frontend; verificar exit code nativo sem mascarar por pipeline PowerShell. Exit0; frontend reconstruído após correção,exit0.
- [x] Recriar apenas serviços afetados, confirmar logs e validar Playwright login, cadastros, listagens/filtros/páginas, tema, header, mobile e JSON português. Cadastros sintéticos dos seis domínios via HTTP; UI paginação/combo/exclusão; não todos formulários/perfis.
- [x] Atualizar checkboxes somente com evidência, registrar limitações e entregar resumo. Não publicar push.

## Convergência 2026-11-12
Evidências: `.superpowers/sdd/2026-11-11-contratos-portugues/retomada-validacao.md`.
Mantidos abertos inventário exaustivo e testes unitários de cada família DTO: cobertura parcial explicitada, não aprovada por inferência. Implementação e cenários integrados passaram; não afirmar cobertura integral. Diretório sem Git.
