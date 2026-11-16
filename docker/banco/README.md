# PostgreSQL 16 e migrations assistidas

Usamos `postgres:16-alpine` oficial, sem Dockerfile próprio ou scripts em `/docker-entrypoint-initdb.d`. O volume é explicitamente `dashboard_postgres_data`, projeto Compose `dashboard`. Não apague volumes (`down -v`, prune etc.). Modo base e dev compartilham esse volume: não são ambientes isolados.

## Antes de qualquer inicialização

Com engine disponível, inventarie `docker compose -p dashboard --env-file docker/.env -f docker/compose.yml ps -a`, `docker ps -a` e `docker volume inspect dashboard_postgres_data`. Confirme com o responsável a origem do volume, versão PostgreSQL, credenciais e backup. Nunca publique saídas contendo credenciais. Mudar `POSTGRES_*` não altera credenciais/dados já inicializados. Não inicie backend contra legado por tentativa.

Após autorização e identificação do volume, suba somente DB conforme [../README.md](../README.md). Inspecione via `psql` ou Database do IntelliJ: `SELECT version();`, `SELECT schemaname, tablename FROM pg_tables WHERE schemaname NOT IN ('pg_catalog', 'information_schema');`. Se existir `public.historico_migrations`, consulte suas versões. Ausência do histórico NÃO prova banco vazio. Antes de aplicar SQL, confira também schemas, views, sequences, constraints e dados e obtenha backup verificável em bases existentes.

## Sequência canônica

Única fonte: `backend/src/main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql`. Nomes futuros seguem `V02_DESCRICAO.sql`, um underscore; somente criar quando existir mudança real. Sem V02 fictícia, Flyway, executor próprio ou aplicação ao reiniciar containers/Java. O agente/desenvolvedor aplica SQL durante uma mudança aprovada.

V01 substitui o antigo `schema.sql`, preservando tabelas/colunas/restrições/índices e plano inicial atuais; acrescenta somente `historico_migrations` (versão, arquivo, data e usuário). Exige `public` sem tabelas, usa `BEGIN`/`COMMIT` e grava V01 na mesma transação. Não reaplicar, não marcar versão antecipadamente, não ignorar erros. Se falhar, a transação não é confirmada; investigue e confira o estado antes de nova tentativa. No IntelliJ, execute o arquivo inteiro na mesma conexão, respeitando a transação; não execute fragmentos nem faça commit após erro.

Novas migrations devem conter alteração e registro de versão na mesma transação, revisadas antes da aplicação. Consulte histórico antes/depois. Não há descoberta/aplicação automática. Para um banco já equivalente ao esquema português mas sem histórico, é necessário inventário detalhado e decisão explícita de baseline assistido; não aplique V01 nem invente equivalência apenas porque Hibernate valida.

## Legado incompatível

`backend/legacy/sql-migrations/V1__...` até `V10__...` são referência histórica, fora dos resources Java. Começam em inglês e V10 renomeia colunas, não todas as tabelas: não produzem o esquema português atual. Não misturar com canônico, renumerar ou aplicar ambos. O verificador em `backend/legacy/scripts/` continua exclusivamente histórico. Conversão de dados legados exige trabalho separado, inventário e aprovação; não existe conversão automática nesta entrega.

Nunca copie V01 para `docker/`, imagens PostgreSQL ou scripts de startup. Java usa `spring.sql.init.mode=never` e `ddl-auto=validate`. Banco vazio sem V01 deve impedir inicialização Java.
