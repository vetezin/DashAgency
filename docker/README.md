# Docker centralizado

Comandos PowerShell a partir da **raiz Dashboard**, Docker Engine disponível e Compose **2.24.4+** (`!override`). Não é necessário mover fontes ou importar cópias: contextos são `backend/` e `frontend/`; Dockerfiles ficam aqui. Não há reload Java: alterações Java exigem rebuild ou execução local no IntelliJ.

## Teste local atual: ahri-tech

Stack de validação autorizada usa projeto `ahri-tech` e volume isolado `dashboard_postgres_teste_data`, já criado explicitamente. O override de teste declara esse volume externo: não o cria nem remove. Não usa o banco antigo `dashboard_postgres_data`.

```powershell
docker compose -p ahri-tech --env-file docker/.env -f docker/compose.yml -f docker/compose.teste.yml up -d --build
```

Endereços: frontend `http://localhost:3000`, API `http://localhost:8000`, PostgreSQL `127.0.0.1:15433`. V01 já aplicada no banco de teste; não reaplicar. Os demais exemplos abaixo usam configuração original `dashboard`; não os misture com esta stack. Credenciais locais ficam em `docker/.env`, sem valores nesta documentação.

## Preparação segura

```powershell
if (-not (Test-Path docker/.env)) { Copy-Item docker/.env.example docker/.env }
```

Edite localmente `docker/.env`: senha PostgreSQL e `JWT_SECRET_KEY` aleatória com pelo menos 32 bytes. Não publique arquivo, saída de `config` real ou segredos. `--env-file` é explícito; não usamos `env_file` de serviço. Variáveis de processo prevalecem sobre o arquivo. Não envie credenciais como build args. `backend/.env` só serve ao Java local, não ao Compose.

Projeto fixado em `dashboard`, volume em `dashboard_postgres_data`. Os comandos usam `-p dashboard` para evitar seleção por diretório/variável de ambiente. **Dev e base compartilham dados; não executar como ambientes separados/simultâneos.** Portas e containers antigos podem conflitar; inventarie e pare somente instâncias identificadas. Nada aqui remove volume ou converte legado. Leia [banco/README.md](banco/README.md) antes de `up` contra recursos existentes.

## Primeiro banco vazio: DB, V01, depois Java

Execute somente após inventário/compatibilidade/backup adequados. Exemplo dev; para modo base, retire `-f docker/compose.dev.yml` de todos os comandos dessa sequência.

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml up -d db
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml exec db sh -c 'pg_isready -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Inspecione o banco. Apenas se vazio e V01 autorizada, copie o arquivo canônico temporariamente para o container e aplique com parada no primeiro erro. Verifique código de saída após cada comando; não siga se houver falha.

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml cp backend/src/main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql db:/tmp/V01.sql
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml exec -T db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -f /tmp/V01.sql'
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml exec -T db sh -c 'echo TABLE public.historico_migrations | psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1'
```

V01 já inclui `BEGIN`/`COMMIT` e registro na mesma transação; não adicionar execução automática. Em PostgreSQL inicializado corretamente, **pule aplicação de V01** e consulte o histórico. Arquivo temporário no container não é nova fonte editável. Alternativa: Database/console SQL do IntelliJ, quando disponível, executando arquivo canônico inteiro na mesma conexão/transação.

## Stack completa (build de produção)

Depois de verificar esquema/histórico:

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml up -d --build
```

Frontend `3000`, API `8000`, DB `5432`. O rewrite `/backend-api/*` é resolvido pelo Next durante build: `INTERNAL_API_BASE_URL=http://backend:8000` é build arg, não apenas variável runtime. Alterar destino de produção exige rebuild; nenhum segredo nesse argumento. O endereço interno não é URL para navegador.

## Desenvolvimento frontend e Java em container

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml up -d --build
```

Frontend `3001`, API `8001`, DB `5433`, sempre loopback. Frontend usa bind mount da fonte original, volumes de dependências e `.next`, com Webpack (`--webpack`) e `WATCHPACK_POLLING` para Windows; Next 16 usa Turbopack por padrão, portanto optamos explicitamente por Webpack neste modo. Após mudar dependências/lockfile, atualize volume explicitamente sem tocar PostgreSQL:

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml run --rm --no-deps frontend npm ci
```

Depois reinicie frontend. Java não recebe bind mount sobre o JAR. Rebuild após editar Java:

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml up -d --build --no-deps backend
```

## Debug remoto Java

Adicione override ao mesmo conjunto dev:

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml -f docker/compose.debug.yml up -d --build backend
```

No IntelliJ, quando disponível: Run/Debug Configurations, Remote JVM Debug, attach a `localhost:5005`, JDK 21, módulo backend. JDWP escuta no container, mas publicação é **127.0.0.1:5005**, nunca pública. Não usar esse override em implantação exposta. `suspend=n` não espera IDE. Para remover debug, recrie backend usando apenas base+dev (`up -d --force-recreate --no-deps backend`). Breakpoints usam as fontes únicas do backend; reconstruir após mudanças.

## Java local no IntelliJ + PostgreSQL Docker

Pare backend container **antes** de iniciar Java; não execute backend/Next containers por acidente. Override local deixa ambos atrás do profile `container` (não ative esse profile).

```powershell
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml stop backend frontend
docker compose -p dashboard --env-file docker/.env -f docker/compose.yml -f docker/compose.dev.yml -f docker/compose.local.yml up -d db
```

Aplique/verifique V01 conforme seção inicial **antes** de Java. Abra raiz no IntelliJ, importe `backend/pom.xml`, selecione JDK 21. Configure working directory **backend/** e classe `com.agencia.financeiro.AplicacaoFinanceira` (ou Maven `spring-boot:run`). Copie `backend/.env.example` para `backend/.env` sem sobrescrever existente e configure credenciais iguais às do DB, URL `jdbc:postgresql://localhost:5433/dashboard_db`, `SERVER_PORT=8001`, CORS `http://localhost:3001` e JWT. Esse `.env` é Java properties: valores sem aspas, não sintaxe shell. Use porta realmente configurada se sobrescreveu `POSTGRES_PORT`.

Rode frontend local em outro terminal com working directory `frontend/` e dependências já disponíveis:

```powershell
$env:INTERNAL_API_BASE_URL='http://localhost:8001'
npm run dev -- --port 3001
```

Não rode backend container simultaneamente. Para voltar à stack Docker, pare Java e Next locais antes do `up` base+dev.

## IntelliJ Services / Compose

Suporte depende de edição/versão/plugins instalados; não presumido. Se houver integração Docker, configure conexão ao engine existente e adicione execução Docker Compose com `docker/compose.yml`, depois overrides desejados na ordem descrita, project name `dashboard`, arquivo de variáveis `docker/.env` e working directory raiz. Services permite ver logs, parar e reconstruir serviços. Na primeira execução selecione **apenas db**, não toda stack, até aplicar/verificar V01. Para Java local selecione base+dev+local, só db. Se a interface não oferecer esses campos, use terminal integrado com comandos explícitos. Não há XML de IDE gerado nem instalação automática.

## Verificação e limites

`docker compose ... config --quiet` valida modelo, não banco, build ou runtime. Para checar sem segredos reais, use arquivo temporário com variáveis sintéticas e `--env-file` apontando explicitamente para ele; não use `.env` real nem publique config real. `docker version` verifica conexão ao engine. Não iniciar Docker Desktop automaticamente. Testes Java: `backend/README.md`. Porta JDWP não deve aparecer em modo base/dev sem override debug.

`depends_on` espera DB saudável, não aplica migrations nem confirma compatibilidade do schema. Não usar `down -v`, prune, migrations legadas, nem inicialização Java contra dados desconhecidos. Build/runtime/E2E só podem ser aprovados após execução real.
