# Migração aprovada para Java

Este documento registra o histórico da troca do backend para Java. As decisões de execução atuais estão no README. O banco novo exige aplicação assistida de `src/main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql` antes de iniciar Java. Os SQLs V1–V10 abaixo estão preservados em `legacy/sql-migrations/`; não compõem a sequência canônica nem convertem o esquema atual.

## Objetivo

Migrar o backend FastAPI para Java 21, Spring Boot, Maven, Spring Data JPA, Spring Security e PostgreSQL. As alterações ficam em backend/. Preservar os contratos usados pelo frontend, regras de negócio, dados e permissões. Python analítico e novos relatórios são evoluções futuras.

## Contratos de implementação

- Pacote raiz `com.agencia.financeiro`, dividido por funcionalidade em `cliente`, `projeto`, `categoria`, `receita`, `despesa`, `empresa`, `usuario`, `plano`, `assinatura`, `autenticacao`, `painel` e `saude`. Cada módulo concentra suas pastas `controller`, `service`, `dao`, `dto`, `model` e `enums`, conforme os componentes existentes. Componentes reutilizáveis ficam em `compartilhado` e a infraestrutura em `configuracao`.
- Classes, métodos e variáveis da aplicação usam nomes em português. Métodos e variáveis seguem camelCase. Métodos impostos por Java, Spring e outras bibliotecas preservam suas assinaturas. O JPA mapeia as colunas físicas em português, e os DTOs mantêm as propriedades JSON do contrato atual.
- Entidades JPA com campos privados, acessores gerados pelo Lombok, construtor padrão e relacionamentos LAZY. A entidade-base compartilhada fornece identificador Long, datas OffsetDateTime de criação e atualização e callbacks JPA. Empresa, usuário, plano e assinatura ficam em seus módulos de domínio.
- Interfaces JpaRepository ficam em `dao/` dentro dos módulos. As buscas por entidade recebem seu identificador e o identificador da empresa autenticada. Projetos mantêm a associação com cliente, e as entidades financeiras mantêm os vínculos existentes. Métodos próprios com nomes em português usam consultas explícitas quando necessário para a resolução pelo Spring Data.
- O contexto da autenticação fornece os identificadores do usuário e da empresa e o papel atual. O serviço de sessão exige autenticação, permissão de edição ou propriedade conforme a operação. Cada serviço resolve sua empresa a partir desse contexto.
- A exceção compartilhada da API representa erros de negócio com status HTTP e mensagem. O tratamento global entrega o campo `detail`. Bean Validation em DTOs, HTTP 422 para entradas inválidas, HTTP 403 para permissões e HTTP 409 para conflitos de integridade.
- Jackson snake_case global. Respostas monetárias BigDecimal como string, preservando o contrato Pydantic. DTOs de request/response explícitos, sem serializar entidades.
- Strings de enum persistidas em minúsculas como no banco legado. BigDecimal para dinheiro. Mutação de múltiplas linhas com @Transactional. Consultas e relacionamentos limitados pela empresa autenticada.

## Frentes

1. Coordenação e autenticação. Bootstrap Maven/Spring, classes compartilhadas, JWT/BCrypt, empresa/usuário/plano/assinatura, login/cadastro/perfil, health e dashboard compatível.
2. Cadastros. Clientes, projetos e categorias, incluindo entidades, DAOs, serviços, controllers, DTOs, enums, validações e testes de regressão.
3. Financeiro. Receitas/despesas, entidades, DAOs, serviços, controllers, DTOs, enums e testes de parcelamento, permissões e isolamento.
4. Persistência e execução. Flyway `V1` a `V9` equivalente às nove revisões Alembic e `V10` para renomear colunas, além de compatibilidade de configuração, Dockerfile, overrides internos, Maven Wrapper e instruções de execução e migração.

## Sequência de validação

- Compilar os módulos juntos e conferir mapeamentos/contratos. Rodar testes unitários e MVC relevantes.
- Aplicar Flyway e validar Hibernate em PostgreSQL descartável. Ensaiar atualização de banco legado com dados sintéticos. Não executar migrações no banco do usuário.
- Validar fluxos HTTP reais, JWT, papéis, duas empresas, relações cruzadas, rollback, dinheiro e erros.
- Validar Docker Compose e build de imagem, conforme acesso ao engine. Compose dev original fixa Uvicorn e requer override. Proxy do frontend de produção pode requerer ajuste de build fora do escopo.
- Revisar a entrega com subagente, resolver problemas e registrar limitações reais. Limpar runtime Python após equivalência verificada, preservando as referências históricas necessárias à migração.

## Estado inicial

Não há repositório Git detectável na pasta, portanto commit depende de um repositório existente. Java 21 e Maven em cache estão presentes. A primeira consulta ao Docker foi negada pelo acesso ao engine e precisa de nova verificação autorizada. Spec Kit não está configurado. As skills writing-plans e subagent-driven-development anteriormente disponíveis deixaram de existir no disco, então este plano segue as instruções globais do usuário e Ponytail.

## Acompanhamento

- [x] Desenho aprovado no chat.
- [x] Implementar as quatro frentes.
- [x] Integrar e validar com PostgreSQL.
- [x] Revisar contratos e segurança.
- [x] Conferir Docker e entregar instruções de execução.

## Resultado da migração inicial

Em 2026-11-10, `mvn verify` concluiu com 41 testes, zero falhas, zero erros e zero testes pulados. A execução incluiu PostgreSQL 16 descartável, Flyway em banco vazio, baseline explícito de esquema legado, Hibernate validate, fluxos HTTP dos módulos, permissões, isolamento entre empresas e rollback de parcelas. A revisão independente encontrou e permitiu corrigir defaults de DTO, os status HTTP de erros do framework, a tolerância do JWT, a busca textual de clientes e a representação OpenAPI.

A imagem `dashboard-backend:migration-test` foi construída e executada. Health, documentação, proteção de rotas, nomes snake_case, schema monetário string, autenticação bearer, usuário sem privilégios e exclusão do .env da imagem foram conferidos. Os Compose padrão/dev passaram em config com seus overrides Java. Os containers exclusivos de teste foram removidos ao terminar.

O .env local recebeu uma chave JWT aleatória e está ignorado pelo Git e pelo Docker. O Python anterior foi preservado em `legacy/` como referência para o esquema V9. A configuração do proxy de build do frontend de produção continua descrita no README para a etapa da stack completa. O banco do usuário exige a identificação da revisão e o baseline correspondente antes da primeira execução Java. A pasta ainda está sem repositório Git para criar commit.

## Revisão de organização por funcionalidade

O usuário solicitou a substituição das camadas globais por módulos de domínio, com nomes em português também nas classes e nos métodos. Essa revisão mantém o escopo em `backend/` e exige conferir imports, consultas JPQL, consultas derivadas dos repositórios, anotações JPA, serialização JSON, OpenAPI e testes após os movimentos e renomeações.

- [x] Reorganizar pacotes e traduzir os identificadores da aplicação.
- [x] Conferir mapeamentos físicos e contratos externos.
- [x] Adaptar e executar os testes de regressão.
- [x] Revisar a estrutura final e registrar os resultados reais.

## Colunas físicas em português

A revisão adiciona a `V10` com `ALTER TABLE ... RENAME COLUMN`. Os arquivos `V1` a `V9` permanecem intactos. A mudança preserva nomes das tabelas, dados, vínculos e contratos HTTP e JSON. Os repositórios com SQL nativo e os mapeamentos JPA passam a apontar para as colunas em português.

Um banco Alembic registra o baseline Flyway equivalente à revisão instalada, de `1` a `9`, e executa as versões pendentes até a `V10`. A execução deve ser ensaiada em banco descartável vazio e em uma cópia legada. A recuperação do Python exige restaurar um backup compatível com o esquema V9.

- [x] Verificar a `V10` em banco vazio e no avanço de um esquema legado com dados sintéticos.
- [x] Validar Hibernate, repositórios e contratos da API após renomear as colunas.

O build limpo executou 41 testes, incluindo integração HTTP e migração legada no PostgreSQL descartável. O script de migrações confirmou a preservação dos registros e a igualdade entre os esquemas finais de uma base vazia e de uma base legada. O Dockerfile compilou a imagem `dashboard-backend:modulos-pt`.
