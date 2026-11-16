# Plano de Implementação: Fase 2 - Gestão de Serviços no Projeto e Kanban

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Permitir a edição de serviços dentro do projeto preservando a receita proporcional ao valor negociado original, e adicionar visualizações Kanban/Lista com colunas customizáveis e 3 essenciais fixas.

**Architecture:** Mapeamento JPA com nova entidade `ColunaKanban`, migração Flyway V09, extensão de `ProjetoServico` com `coluna_id` e `ordem_na_coluna`, recalculador de saldo no `ProjetoService`, e frontend com visões alternáveis (Tabular e Board drag-and-drop).

**Tech Stack:** Java 21, Spring Boot, PostgreSQL, Next 16, React, Lucide Icons.

**Spec:** `docs/superpowers/specs/2026-11-16-fase2-servicos-kanban-design.md`

## Global Constraints
- Nenhuma dependência externa adicional.
- Banco de dados e Docker existentes mantidos.
- Preservar regras de tenant e imutabilidade dos orçamentos aprovados.
- Cobertura por testes unitários e de integração antes da conclusão.

---

### Task 1: Backend - Schema Flyway V09 e Entidade ColunaKanban

**Files:**
- Create: `backend/src/main/resources/db/migration/V09__kanban_servicos_projeto.sql`
- Create: `backend/src/main/java/com/agencia/financeiro/projeto/model/ColunaKanban.java`
- Modify: `backend/src/main/java/com/agencia/financeiro/projeto/model/ProjetoServico.java`
- Test: `backend/src/test/java/com/agencia/financeiro/projeto/ColunaKanbanRepositoryTest.java`

- [ ] **Step 1: Escrever teste de repositório para ColunaKanban e inicialização padrão**
- [ ] **Step 2: Executar teste e validar falha**
- [ ] **Step 3: Criar Migração V09__kanban_servicos_projeto.sql adicionando colunas_kanban e FKs**
- [ ] **Step 4: Criar modelo ColunaKanban e atualizar ProjetoServico com a referência**
- [ ] **Step 5: Executar teste e validar sucesso**

---

### Task 2: Backend - Serviços do Projeto e Lógica de Recálculo Financeiro

**Files:**
- Modify: `backend/src/main/java/com/agencia/financeiro/projeto/service/ProjetoService.java`
- Modify: `backend/src/main/java/com/agencia/financeiro/projeto/controller/ProjetoController.java`
- Test: `backend/src/test/java/com/agencia/financeiro/projeto/ProjetoServiceFase2Test.java`

- [ ] **Step 1: Escrever teste unitário validando a regra do mínimo de 1 serviço e recálculo da Receita Prevista**
- [ ] **Step 2: Executar e validar falha**
- [ ] **Step 3: Implementar métodos de adicionar, remover e atualizar quantidade de serviço com recálculo**
- [ ] **Step 4: Executar os testes e validar que passaram**

---

### Task 3: Backend - API Colunas Kanban e Movimentação de Cards

**Files:**
- Create: `backend/src/main/java/com/agencia/financeiro/projeto/controller/ColunaKanbanController.java`
- Modify: `backend/src/main/java/com/agencia/financeiro/projeto/service/ColunaKanbanService.java`
- Test: `backend/src/test/java/com/agencia/financeiro/projeto/ColunaKanbanServiceTest.java`

- [ ] **Step 1: Escrever testes para CRUD de colunas customizadas e proteção das essenciais**
- [ ] **Step 2: Executar e validar falha**
- [ ] **Step 3: Implementar endpoints e service com migração de serviços para 'Pendente' na exclusão**
- [ ] **Step 4: Executar os testes e validar aprovação**

---

### Task 4: Frontend - Gerenciador de Serviços e Alocação no Projeto

**Files:**
- Modify: `frontend/app/dashboard/projetos/[id]/page.tsx`
- Create: `frontend/components/dashboard/projeto-servicos-lista.tsx`
- Test: `frontend/tests/projeto-servicos-fase2.test.cjs`

- [ ] **Step 1: Escrever teste de interface para inclusão/remoção de serviços no projeto com aviso de mínimo 1**
- [ ] **Step 2: Executar e validar falha**
- [ ] **Step 3: Implementar a Lista Tabular com alteração direta de quantidades e inclusão via Catálogo**
- [ ] **Step 4: Executar testes e validar aprovação**

---

### Task 5: Frontend - Visão Kanban e Alternância de Telas

**Files:**
- Create: `frontend/components/dashboard/projeto-kanban-board.tsx`
- Modify: `frontend/app/dashboard/projetos/[id]/page.tsx`
- Test: `frontend/tests/projeto-kanban.test.cjs`

- [ ] **Step 1: Escrever teste para alternância das visões Quadro/Lista e movimentação de cards**
- [ ] **Step 2: Executar e validar falha**
- [ ] **Step 3: Implementar o Quadro Kanban com colunas arrastáveis/configuráveis e sincronização**
- [ ] **Step 4: Executar testes e validar aprovação (`node --test` e `npx tsc --noEmit`)**

---

### Task 6: Validação End-to-End e Fechamento

**Files:**
- Monitoramento e E2E via browser no container Docker.

- [ ] **Step 1: Compilar backend e frontend no Docker (`docker compose up -d --build`)**
- [ ] **Step 2: Acessar a aplicação no navegador via Playwright/Browser tool**
- [ ] **Step 3: Validar a aprovação da Fase 1 -> edição de serviços na Fase 2 -> Kanban em tempo real**
- [ ] **Step 4: Emitir relatório de encerramento**
