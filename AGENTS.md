# AGENTS.md — Dashboard

## 1. Escopo e Governança Geral
- Estas instruções valem para todo o projeto Dashboard e seus subdiretórios.
- **Datas e Fusos:** A API é a autoridade final; o fuso horário da empresa é o contexto de “hoje”. Se ausente, utilize UTC.
- **Imutabilidade do Passado:** Não criar compromissos ou lançamentos retroativos antes de hoje, salvo autorização explícita. Edição/remoção de passados deve obedecer a travas de integridade financeira e de histórico.

## 2. Governança de Ambientes, Docker e Bancos de Dados
- **Protocolo de Segurança para Migrations:** Antes de aplicar qualquer migration em bancos Docker persistentes: (1) Execute um `pg_dump` completo registrando SHA-256 e tamanho; (2) Valide o schema atual; (3) Aborte em caso de divergência. Nunca aplique migrações sem preflight e backup.
- **Gestão de Volumes e Containers:** Proibido o reuso de volumes de teste existentes (`dashboard_postgres_teste_data`) para validações temporárias. Validações isoladas devem usar exclusivamente armazenamento `tmpfs`. Nunca inicie containers que compartilhem o volume ativo sem isolamento.
- **Portas e Containers Canônicos:** Validações Docker devem usar sempre as portas e serviços originais/canônicos definidos nos compose do projeto. É proibido criar containers paralelos, stacks duplicadas ou alterar portas para validações ad-hoc (exceto perfis/overrides oficiais já previstos no projeto).
- **Sincronização com Docker:** Toda atualização de código, configuração, dependência, migration, Dockerfile ou compose deve ser refletida no ambiente Docker correspondente (rebuild/recreate/restart conforme necessário), mantendo runtime e repositório alinhados.
- **Proteção de Ambientes Concorrentes (Testes):** Ao rodar suítes de teste (Maven), sempre utilize a guarda de proteção em variáveis de ambiente (ex.: `if (Test-Path Env:TEST_DATABASE_URL) { throw 'BLOQUEADO' }`) para evitar apontamentos acidentais para staging/produção.
- **Build via Docker:** O build de imagens (`docker compose build`) deve ser o único meio de compilação. Nunca execute Maven/build diretamente no host Windows se o ambiente Docker já provê um build containerizado.

## 3. Regras de Negócio e Domínio (Projetos, Orçamentos e Kanban)
- **Imutabilidade de Origem:** Projetos convertidos de orçamentos não podem ter o Cliente alterado nem ser excluídos (integridade histórica).
- **Mínimo Operacional:** Um projeto deve conter ao menos 1 serviço. A exclusão do último serviço é blocked no backend.
- **Recálculo Dinâmico (Delta Financeiro):** Se o projeto veio de um orçamento, a Receita Prevista é: `Valor Negociado + (Soma Serviços Atuais - Soma Serviços do Orçamento Original)`.
- **Resiliência do Kanban:** A coluna "Pendente" (ordem 1) é essencial e nunca pode ser renomeada ou excluída. Se outra coluna for excluída, seus serviços retornam automaticamente para "Pendente".
- **Proteção de Cancelamento:** Exige motivo formal de 50+ caracteres e é uma ação irreversível.

## 4. Arquitetura e Organização do Backend (Java / Spring Boot)
- **Organização por Domínio:** Estrutura modularizada por domínio (ex: `projeto/controller`, `projeto/service`, `projeto/repository`, `projeto/model`, `projeto/dto`).
- **Paridade com Docker/IDE:** A pasta `backend/` no repositório deve espelhar fielmente o código, estrutura e artefatos que entram no build/contexto Docker, sem divergências ocultas. Isso garante que a abertura no IntelliJ reflita exatamente o que é validado/executado em container e permita verificar padrões com segurança.
- **Responsabilidade das Camadas e Isolamento de DTOs:**
  - **Controller:** Apenas recebimento HTTP, validação estrutural (`@Valid`), chamada ao Service e retorno do Response DTO. Sem regras de negócio ou transações.
  - **Service:** Concentra **toda** a regra de negócio, cálculos, validações relacionais e controle transacional (`@Transactional`).
  - **Repository:** Exclusivo para operações de banco via Spring Data JPA.
  - **Isolamento de Entidades (Regra Anti-Exposição):** Entidades JPA (`model/`) **nunca** devem ser recebidas ou devolvidas diretamente pela API (nem como Request nem como Response). A comunicação externa ocorre exclusivamente através de DTOs (`record`), blindando o modelo de persistência.
- **Convenções de Código:**
  - **Enums por Módulo:** Devem ficar em um pacote `enums` dentro do próprio domínio, nunca na raiz de modelos.
  - **DTOs em Records:** Preferir Java `record` para DTOs.
  - **Injeção de Dependências:** Obrigatória por construtor com atributos `final` (ou `@RequiredArgsConstructor`). Proibido `@Autowired` em campos.
  - **Lombok Controlado:** Evitar `@Data` em entidades JPA. Usar `@Getter` e `@Setter` pontuais.
  - **Precisão Financeira:** Uso obrigatório de `BigDecimal` no Java mapeado para `NUMERIC` no PostgreSQL.
- **Tratamento e Hierarquia de Exceções:**
  - **Exceções Específicas de Domínio:** Criar classes de exceção customizadas e expressivas para cada regra de negócio violada (ex.: `ProjetoNaoEncontradoException`, `ServicoMinimoObrigatorioException`, `OrcamentoImutavelException`).
  - **Exceções Globais para Problemas Repetidos:** Utilizar exceções genéricas reaproveitáveis para problemas transversais (ex.: `EntidadeNaoEncontradaException` genérica com ID/parâmetro, `ValidacaoNegocioException`).
  - **Centralização via `@RestControllerAdvice`:** Todo tratamento de erro convergir para o advisor global.
  - **Payload de Resposta Único:** O JSON de erro retornado ao cliente contendo obrigatoriamente: `timestamp`, `status`, `error`, `message` e `path`.
  - **Segurança de Erros:** Proibido expor stack traces, detalhes de banco de dados (`DataIntegrityViolation` crua) ou mensagens internas de infraestrutura ao cliente. Erros de sistema devem retornar HTTP 500 genérico, registrando o erro real apenas nos logs do servidor.

## 5. Segurança, Autenticação e Configuração
- **Gestão de Segredos (.env):** Chaves sensíveis, strings de conexão e parâmetros JWT (`JWT_SECRET`) geridos via variáveis de ambiente. O repositório deve conter um `.env.example`, mantendo o `.env` real fora do Git.
- **Identidade e Contexto:** O ID do usuário logado deve ser extraído unicamente do contexto de segurança do servidor (`SecurityContext`), jamais confiando em dados do payload do cliente.
- **Mitigação de Brute Force:** Endpoints sensíveis (como `/api/auth/login`) devem possuir Rate Limiting e bloqueio temporário por IP/credencial após falhas consecutivas.

## 6. Padrões de Frontend, Máscaras e Usabilidade
- **Consistência Visual (Headers):** Páginas internas utilizam cabeçalho padronizado contendo título, subtítulo e ícone automático mapeado no `sidebar.tsx`.
- **Visão Dual:** Suporte a alternância otimizada entre Kanban (Drag-and-Drop) e Lista, utilizando `useTransition` para evitar flicker.
- **Estilo de Ações Secundárias:** Botões de detalhamento em listagens seguem o padrão de destaque secundário (`sky-50 / text-sky-700`), reservando a cor primária para ações principais.
- **Máscaras e Sanitização:** Aplicação de máscaras visuais em tempo real (moeda, documentos, telefones) e sanitização no envio para a API.
- **Placeholders e Feedback:** Uso de placeholders exemplificativos em todos os inputs e sinalização visual clara de erros de preenchimento.

## 7. Qualidade, Testes, Documentação e Convenção de Commits
- **Validação E2E (Playwright + Docker):** Telas e fluxos funcionais criados/alterados devem ser validados via Playwright em ambiente Docker, cobrindo inputs, erros e fluxos de sucesso. Não declarar testes como concluídos sem evidência real.
- **Governança de Documentação e Rastreabilidade:** Toda alteração relevante de comportamento, contrato de API, persistência ou regra de negócio deve ser documentada de forma clara no repositório, preparando o terreno para futura sincronização com o Notion.
- **Padrão de Commits Semânticos:** Todo commit local deve seguir o padrão convencional:
  - `feat`: Adição de nova funcionalidade.
  - `fix`: Correção de bug.
  - `refactor`: Refatoração de código sem alteração de comportamento.
  - `docs`: Atualização exclusiva de documentação.
  - `test`: Adição ou correção de testes.
  - `chore`: Atualizações de build, dependências ou tarefas auxiliares.
- **Boas Práticas de Git:** Adicionar apenas arquivos estritamente relacionados à tarefa (`git add` pontual). **Nunca executar `git push` sem autorização explícita.**
