# Revisão e padronização Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Corrigir os quatro problemas funcionais encontrados e uniformizar código próprio sem quebrar persistência ou contratos.

**Architecture:** Preservar Java/Spring/JPA e Next.js existentes. Conversão JPA explícita nos atributos; manter valores persistidos e JSON. Reutilizar funções existentes de listagem e estados de interface.

**Tech Stack:** Java 21, Spring Boot 3.5.16, Maven, PostgreSQL, Next.js, TypeScript e Tailwind.

**Spec:** Requisitos consolidados nesta conversa e neste documento; não existe especificação formal adicional para esta revisão.

## Global Constraints

- Não usar `@Enumerated`.
- Manter entidades persistidas como classes normais.
- Manter DTOs record; mover contexto autenticado para pacote adequado, sem transformá-lo em entidade.
- Decisão aprovada: manter `AttributeConverter` e `@Converter`, retirar `autoApply` e usar `@Convert` explicitamente nos atributos.
- Não alterar valores do banco, JSON, rotas, claims JWT ou nomes obrigatórios das bibliotecas.
- Traduzir identificadores internos próprios; não traduzir classes Tailwind como `w-full`.
- Java com quatro espaços; frontend com dois espaços, aspas simples e sem ponto e vírgula; retirar espaços finais e uniformizar blocos multilinha nos arquivos tocados.
- Sem novas dependências ou formatter instalado. Preservar alterações concorrentes; reler arquivos antes de editar.
- Workspace sem Git na raiz: não inicializar repositório nem criar commit artificialmente.

## Review Focus

- Alteração de status deve remover registro incompatível com filtro e atualizar totais.
- Consulta antiga não pode substituir resultado de filtro atual, inclusive quando falha.
- Falha de carregamento precisa aparecer antes de estados vazios, com nova tentativa.
- Categoria inativa já vinculada deve permanecer identificável; envio exige substituta ativa.
- Conversão explícita deve continuar lendo e gravando os mesmos textos portugueses, mantendo JSON legado.

---

### Task 1: Persistência explícita e contexto autenticado

**Files:** `backend/src/main/java/com/agencia/financeiro/{assinatura,empresa,categoria,usuario,despesa,projeto,receita}/enums/*.java`; entidades correspondentes em `model/`; `autenticacao/model/UsuarioAutenticado.java` e consumidores; testes em `backend/src/test/java/`.

**Interfaces:** Preservar tipos dos atributos, assinaturas dos converters, valores persistidos e acessores do contexto autenticado. Mover contexto para `autenticacao/seguranca/UsuarioAutenticado.java`, atualizando imports.

- [x] Criar teste que verifica os sete converters e os atributos persistidos correspondentes: conversão explícita presente, aplicação automática desativada e ausência de `@Enumerated`.
- [x] Executar teste e confirmar falha pela configuração automática atual.
- [x] Retirar `autoApply = true`; adicionar `@Convert(converter = ...class)` nos atributos correspondentes, incluindo todas as utilizações reais dos sete tipos.
- [x] Mover contexto autenticado e atualizar todos os consumidores; preservar record não persistido fora de `model`.
- [x] Executar teste direcionado e suíte Maven disponível; registrar separadamente limitações de integração com banco.

### Task 2: Listagens financeiras consistentes

**Files:** `frontend/app/dashboard/categorias/page.tsx`, `frontend/app/dashboard/receitas/page.tsx`, `frontend/app/dashboard/despesas/page.tsx`.

**Interfaces:** Preservar clientes API e parâmetros existentes; listagem deve sempre refletir filtros atuais.

- [x] Reproduzir alteração de status sob filtro e consulta com respostas fora de ordem; usar infraestrutura disponível, sem instalar dependências.
- [x] Reutilizar carregamento atual após mutação; garantir atualização de registros e totais.
- [x] Invalidar resultados obsoletos na limpeza do efeito, incluindo erros e estado de carregamento; permitir nova consulta após mutação sem desmontar página.
- [x] Verificar filtros de categoria/status, busca rápida, alteração de status e totais. Manter teste reproduzível usando ferramentas já disponíveis.

### Task 3: Erros e categoria inativa nos formulários

**Files:** `frontend/components/dashboard/revenue-form.tsx`, `frontend/components/dashboard/expense-form.tsx` e consumidores diretos.

**Interfaces:** Preservar payloads públicos; categoria selecionada para envio deve ser ativa e do tipo correto.

- [x] Reproduzir falha de carregamento e edição com categoria atual inativa.
- [x] Separar erro de carregamento do feedback de envio; exibir erro antes dos estados vazios e oferecer nova tentativa.
- [x] Exibir categoria vinculada inativa com indicação explícita, sem oferecê-la como substituta válida; explicar necessidade de categoria ativa mesmo quando não houver nenhuma disponível.
- [x] Validar bloqueio de envio com vínculo inativo, substituição ativa e comportamento em criação normal.

### Task 4: Nomenclatura e formatação local

**Files:** Arquivos das tarefas anteriores; `backend/src/main/java/com/agencia/financeiro/{cliente,projeto,painel,autenticacao}/service/*.java`; `autenticacao/seguranca/ConversorAutenticacaoUsuario.java`; `autenticacao/configuracao/ConfiguracaoSeguranca.java`; `compartilhado/exception/TratadorExcecoesApi.java`; controllers de autenticação/empresa; repositories de categoria/receita/despesa; `frontend/components/dashboard/sidebar.tsx`; `frontend/lib/categories.ts`; formulários e consumidores diretos.

**Interfaces:** Somente nomes internos e imports/exportações coordenadas. Não traduzir contratos externos nem fazer renomeação transversal de pacotes service/controller/dto/dao.

- [ ] Renomear variáveis confirmadas: totals/totais, searchDigits/digitosBusca, projectStatus/filtroStatus, access/acessoPermitido, profit/lucro, margin/margem e demais variáveis locais inequívocas identificadas na revisão. (frontend concluído e revisado; backend concluído: profit→lucro, margin→margem, apiException→excecaoApi, claim→reivindicacao, number→numero, lambdas session/auth/resource; access/totals/searchDigits/projectStatus não existem no backend)
- [x] Traduzir nomes internos dos formulários de receita/despesa, cliente de categorias e sidebar; atualizar todos os consumidores reais. Preservar caminhos de arquivos para reduzir alcance. (frontend aprovado em revisão independente)
- [x] Uniformizar indentação, blocos multilinha, alinhamento e espaços finais nos arquivos tocados; não reformatar árvore inteira. (frontend e backend concluídos)
- [x] Executar TypeScript separadamente do build, pois Next permite ignorar erros de tipagem na configuração atual; executar Maven e verificações disponíveis. (frontend: tsc aprovado, build aprovado, 27/27 Playwright; backend: Maven offline 67 aprovados, 10 integração ignoradas)

### Task 4B: Delegação arquitetural aprovada

**Requisitos completos:** `.codex-tmp/revisao-20261111/arquitetura-brief.md`.

- [x] Criar services donos de Saúde, Usuário, Plano e Assinatura, sem repositories artificiais ou endpoints novos.
- [x] Substituir acesso a repositories alheios por services donos, preservando isolamento, permissões, transações, locks e erros existentes.
- [x] Mover totais financeiros para módulos de receita/despesa, com services exclusivos de consulta para evitar ciclos.
- [x] Atualizar testes e adicionar cobertura de delegação/coordenação; executar Maven e revisão independente.

### Task 5: Revisão e entrega

- [ ] Revisão independente dos arquivos alterados, verificando contratos, acessibilidade, persistência explícita e concorrência dos efeitos.
- [ ] Validar fluxos frontend no navegador com ferramentas disponíveis; registrar limitações de acesso/serviços.
- [ ] Conferir ausência de `@Enumerated`, integridade dos sete mapeamentos e referências antigas dos identificadores renomeados.
- [ ] Consolidar resultados reais, arquivos e pendências. Não declarar teste aprovado apenas por existir. Sem push.
