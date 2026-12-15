# Backend Java

API financeira em Java 21 com Spring Boot, Spring Data JPA, Spring Security e PostgreSQL. Os contratos seguem os caminhos `/api/...`, nomes JSON em `snake_case` e respostas monetárias como strings. O tratador global de erros devolve `timestamp`, `status`, `error`, `message` e `path`; mantém `detalhe` para os clientes atuais (texto ou lista de erros de campo), além de `codigo` quando definido pela regra de negócio.

A organização é por funcionalidade. Cada módulo concentra suas camadas `controller`, `service`, `dao`, `dto`, `model` e `enums`, conforme os componentes que utiliza. Os DTOs de entrada e saída ficam juntos em `dto/`. Classes, métodos e variáveis da aplicação usam nomes em português, com métodos e variáveis em camelCase. Lombok gera os acessores simples das entidades e dos DTOs mutáveis.

```text
com/agencia/financeiro/
├── cliente/
│   ├── controller/
│   ├── service/
│   ├── dao/
│   ├── dto/
│   └── model/
├── projeto/
├── categoria/
├── receita/
├── despesa/
├── empresa/
├── usuario/
├── plano/
├── assinatura/
├── autenticacao/
├── painel/
├── saude/
├── compartilhado/
└── configuracao/
```

Os módulos de domínio seguem a mesma divisão de camadas do exemplo de cliente. As regras reutilizadas entre módulos ficam em `compartilhado`, e a infraestrutura do Spring fica em `configuracao`. As entidades JPA mapeiam as colunas em português, e os serviços delimitam as transações e o acesso por empresa. O JSON mantém os nomes que o frontend já consome. O código Python anterior está em `legacy/` como referência para o esquema V9.

O endpoint de dashboard preserva os valores demonstrativos da versão anterior. Os relatórios reais e as rotinas analíticas futuras precisam de seus critérios próprios de produto. Nesta migração, a busca textual de clientes também foi corrigida para filtrar corretamente quando o texto informado não contém dígitos. Receitas e despesas rejeitam entradas que não comportam pelo menos um centavo em cada parcela ou ultrapassam o limite monetário do banco.

## Execução local

Execute os comandos a partir de `backend/`. O Maven Wrapper inclui os scripts oficiais Apache e usa Maven 3.9.11. O primeiro uso precisa baixar o Maven e as dependências se eles ainda não estiverem em cache.

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Preencha `JWT_SECRET_KEY` com pelo menos 32 bytes aleatórios e ajuste a conexão PostgreSQL. Um segredo local pode ser gerado pelo PowerShell.

```powershell
$jwtBytes = [byte[]]::new(32)
$generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$generator.GetBytes($jwtBytes)
$generator.Dispose()
[Convert]::ToBase64String($jwtBytes)
```

O arquivo `.env` é lido do diretório de execução como Java properties. Escreva os valores sem aspas. Variáveis de ambiente do processo têm precedência. A URL JDBC e as credenciais ficam em `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`. Para compatibilidade com os Compose existentes, também é aceita `DATABASE_URL=postgresql+psycopg://usuario:senha@host:porta/banco`. Credenciais explicitamente configuradas com `SPRING_DATASOURCE_*` têm precedência sobre as contidas na URL legada.

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Em Linux/macOS, use `sh mvnw test` e `sh mvnw spring-boot:run`. A API usa `http://localhost:8000`, a rota de saúde fica em `/api/saude`, a documentação em `/docs` e o esquema OpenAPI em `/openapi.json`.

## Docker

Infraestrutura canônica em [../docker/README.md](../docker/README.md): stack completa, hot reload frontend, rebuild Java, Services/Compose no IntelliJ, debug remoto em `127.0.0.1:5005` e Java local com PostgreSQL Docker. Fontes permanecem nesta pasta; Dockerfile em `docker/backend/` compila JAR com Maven e executa Java 21 sem privilégios. Não existem mais Compose/overrides Java na raiz/backend.

Antes de iniciar Java, inventarie o volume e aplique/verifique a V01 de forma assistida. Para Java local no IntelliJ: importe `pom.xml`, JDK 21, classe `com.agencia.financeiro.AplicacaoFinanceira`, working directory `backend/`, backend container parado. O `.env.example` local usa DB `localhost:5433`, API `8001` e frontend `3001`; ajuste credenciais iguais às de `docker/.env`. O padrão de `SERVER_PORT` sem configuração continua `8000`.

Compose usa JDBC `db:5432`, não o endereço local. Frontend de produção recebe o destino do proxy no build. Segredos e artefatos locais são excluídos dos contextos. Base e dev preservam o mesmo `dashboard_postgres_data`; não são bancos isolados.

## Rotas da API

| Recurso | Caminho |
| --- | --- |
| Autenticação | `/api/autenticacao/entrar`, `/api/autenticacao/cadastrar-empresa` e `/api/autenticacao/usuario-atual` |
| Empresa da sessão | `/api/empresas/atual` |
| Cadastros | `/api/clientes`, `/api/projetos` e `/api/categorias` |
| Lançamentos | `/api/receitas` e `/api/despesas` |
| Resumo e saúde | `/api/painel/resumo` e `/api/saude` |

O OpenAPI lista os caminhos em português. Os caminhos e parâmetros antigos continuam disponíveis para o frontend atual. Os nomes dos campos JSON e os valores recebidos e devolvidos pela API seguem o contrato existente.

## Banco inicial

Única fonte canônica: `src/main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql`, derivada do antigo `schema.sql` sem mudar domínio, com histórico SQL e transação explícita. Aplicação assistida com `psql -v ON_ERROR_STOP=1`, ou console IntelliJ na mesma transação, **antes** de iniciar backend em banco vazio. V01 exige schema public sem tabelas; não é reaplicável, conversão de legado ou baseline de banco existente. Consulte [procedimento de banco](../docker/banco/README.md) e comandos em [Docker](../docker/README.md).

`spring.sql.init.mode=never`; Hibernate mantém `ddl-auto=validate`. Não há Flyway, executor próprio ou migrations no startup/restart. Evoluções reais usam nomes `V02_DESCRICAO.sql` com um underscore e registro de versão na mesma transação; nenhuma versão futura criada antecipadamente. A V10 adiciona `projetos.valor_negociado` para guardar o valor negociado na conversão de orçamento; registros históricos permanecem sem valor até haver uma fonte confiável para recuperá-lo. Aplique a V10 após a V09, com backup e preflight, antes de iniciar esta versão sobre um banco persistente.

SQLs V1–V10 preservados em `legacy/sql-migrations/`, verificador em `legacy/scripts/verify-migrations.ps1`. A sequência histórica mantém tabelas inglesas e não equivale ao esquema atual português. Não misturar com V01. Bases existentes exigem inventário, backup e decisão de compatibilidade/baseline separada.

## Testes de integração

`IntegracaoBackendTest` usa PostgreSQL de teste para verificar rotas, autenticação e operações de domínio. Prepare uma base descartável, aplique V01 manualmente pelo mesmo procedimento documentado (direcionado explicitamente à base de teste) e só então aponte `TEST_DATABASE_URL`, `TEST_DATABASE_USERNAME` e `TEST_DATABASE_PASSWORD` antes de `mvnw test`. Nunca use dados reais. Testes não inicializam esquema automaticamente. Sem URL de teste, testes de integração ficam ignorados; os unitários executam. Não baixar dependências sem autorização; para cache disponível, use `mvnw.cmd -o test`.
