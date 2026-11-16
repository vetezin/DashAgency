# Dashboard mensal Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Conectar dashboard a parcelas reais da empresa, acumuladas do início do mês até hoje por vencimento.

**Architecture:** Duas agregações diárias nos repositórios existentes; PainelService obtém empresa autenticada e calendário America/Sao_Paulo. Frontend consome endpoint agregado, mantém strings decimais e converte apenas coordenadas do Recharts.

**Tech Stack:** Java 21, Spring Boot 3.5, JPA, BigDecimal, Next/React, Recharts 2.15.0, node:test.

**Spec:** docs/superpowers/specs/2026-11-12-dashboard-mensal-design.md

## Global Constraints

- Sem Git, commits, servidores, Docker, instalação ou gravações manuais no banco.
- Preservar cards, contratos page/size e modais preexistentes.
- Somar valor das parcelas, excluir cancelados e filtrar empresa/vínculos no banco.
- Cards e série usam mesmo período inclusivo; dinheiro exato fora de coordenadas.

## Review Focus

- Hoje no primeiro dia e fevereiro bissexto: calendário inclui apenas datas da janela.
- Parcelas futuras e canceladas não entram nos agregados.
- Empresas e vínculos distintos não podem misturar dados.
- Centavos e valores grandes não perdem precisão na apresentação.
- Falha de API não parece zero; receita zero não produz margem inventada.

---

### Task 1: Resumo real no backend

**Files:** PainelService.java, PainelResponse.java, ReceitaRepository.java, DespesaRepository.java; nova projeção painel/model/TotalDiario.java; testes painel/service/PainelServiceTest.java e painel/dao/PainelConsultaTest.java.

**Interfaces:** repositórios `agruparPorVencimento(Long empresaId, LocalDate inicio, LocalDate fimExclusivo)` retornam List<TotalDiario>; PainelResponse adiciona inicio, fim e serieDiaria com data/receitas/despesas acumuladas BigDecimal.

- [x] Escrever testes de calendário, centavos, margem zero/negativa, principal e contrato das consultas com cancelados/intervalo/empresa.
- [x] Executar testes e observar falha antes de implementar (TotalDiario ainda inexistente).
- [x] Implementar agregações por dia no banco e serviço read-only, sem entidades completas.
- [x] Executar suíte backend; registrar impedimentos de ambiente e integração real.

### Task 2: Dashboard e precisão visual

**Files:** frontend/app/dashboard/page.tsx; frontend/lib/dashboard.ts; frontend/tests/dashboard.test.cjs.

**Interfaces:** `obterResumoPainel(signal?: AbortSignal): Promise<ResumoPainel>` via apiRequest; `formatarDecimal(valor: string): string` preserva centavos; `prepararSerie` gera apenas coordenadas numéricas, sem somas.

- [x] Escrever testes de dinheiro exato/negativo, coordenadas sem agregação e endpoint; executar e observar falha (dashboard.ts inexistente). Testes de árvore/layout/estados adicionados após conexão, sem reivindicar RED nesses testes suplementares.
- [x] Conectar cards, faixa de atalhos, gráfico e tabela; Skeleton/erro retry/vazio, abort de requisição desmontada.
- [x] Executar testes próprios, suíte frontend disponível e `tsc --noEmit`; não editar testes de contratos alheios.

### Task 3: Fechamento

- [x] Conferir arquivos próprios, requisitos e limitações. Sessão principal fará revisão independente e validação Docker/navegador.
- [x] Registrar evidências neste plano. Não realizar commits.

## Registro de execução

Ruling: ambiente sem Git e instrução explícita sem commits/servidores; execução inline sem scripts SDD dependentes de Git. Plano e este registro substituem ledger temporário. Aprovação já concedida; sem novo gate humano.

Pre-flight: frontend consome nomes JSON explícitos de PainelResponse; dinheiro serializado por ConfiguracaoJson. Mesma série alimenta último acumulado/cards. Nenhuma mudança em listagens/controladores/PaginaResponse ou componentes compartilhados.

Task 1 complete: `backend/mvnw.cmd -o test`: 152 testes, 0 falhas, 0 erros, 15 ignorados. Inclui 5 novos testes de serviço e 1 guarda estrutural de consulta. Avisos preexistentes Mockito/Java agent. Teste de consulta verifica a JPQL, não executa SQL nem prova isolamento em banco real.

Task 2 complete: `node --test tests/*.test.cjs`: 22 passaram, 0 falhas (incluindo 6 novos testes do painel e testes paralelos da sessão principal). `node_modules/.bin/tsc.cmd --noEmit`: exit 0. Harness de árvore React testa loading/cards/ordem/linhas/tabela/erro/retry/vazio/abort sem DOM; não substitui navegador.

Task 3 complete: autor fez conferência estática do escopo; revisão independente fica com sessão principal conforme delegação. Sem falhas preexistentes observadas nas suítes executadas. Integração PostgreSQL (15 testes condicionais), consultas reais do painel, autenticação HTTP e validação visual/E2E não executadas por ausência de ambiente autorizado. Sem build Next, deploy, Docker, servidores, instalação, banco manual ou commits.

## Validação complementar — sessão principal

- Revisão independente final sem achados acionáveis.
- Docker backend/frontend atualizado, sem banco/volume alterado; dashboard aberto em http://localhost:3000/dashboard.
- Suite final: frontend24/24, TypeScript aprovado; Surefire152 testes/0 falhas/0 erros/15 ignorados.
- HTTP real: resumo200, datas01/11–12/11,12 pontos comparados em centavos às parcelas das listagens; sem token401. Dados existentes vencem15/11,20/11 e20/12, portanto resultado atual correto é zero.
- Segunda empresa: listagens vazias e resumo zero. Não prova isolamento de agregados não zero em PostgreSQL.
- Navegador: loading, vazio real,503/retry; duas linhas e tabela diária com resposta interceptada somente no navegador; mobile390 e desktop1440 sem overflow. Interceptações removidas, nenhum lançamento criado/alterado.
- Limite explícito: execução SQL com somas não zero, cancelados e empresas concorrentes permanece não comprovada por integração real. Testes unitários/guarda JPQL não substituem isso. E2E em .superpowers/sdd/2026-11-12-fluidez-carregamento/validar-dashboard.cjs.

Ruling: manter campos legados de distribuições vazios e comparação null em vez de fabricar dados; não usados no dashboard aprovado. Consumidores externos devem tolerar comparação indisponível. Referência America/Sao_Paulo documentada, independente do fuso do host; fuso por empresa é evolução fora deste escopo.

