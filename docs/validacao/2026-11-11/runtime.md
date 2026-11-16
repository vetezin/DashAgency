# Frente D — Runtime e contratos de entrega

**Data:** 11/11/2026, 20:06–20:09 BRT. **Alvo:** projeto Compose `ahri-tech`, portas 3000/8000/15433. Auditoria sem browser, fixtures, mutações de dados, instalação ou mudanças de produto.

## Resultado

| Cenário | Resultado observado | Evidência |
| --- | --- | --- |
| Serviços e identidade | 3 containers `ahri-tech` em execução. Docker 29.1.3; Compose 2.40.3. | `runtime-stack-inicial.log` |
| Health | PostgreSQL `healthy`. Backend/frontend **não possuem healthcheck Docker**; disponibilidade HTTP verificada separadamente. | `runtime-stack-inicial.log`, `runtime-stack-final.log` |
| Exposição de portas | Somente `127.0.0.1`: 3000, 8000, 15433. Sem publicação JDWP. | `runtime-stack-inicial.log` |
| Frontend/API/proxy reais | `/` frontend 200; API `/api/saude` 200; frontend `/backend-api/api/saude` e `/backend-api/api/health` 200 com `{"status":"ok"}`. | `runtime-http.log`, `runtime-stack-final.log` |
| CORS, origem permitida | **FALHOU:** preflight de `http://localhost:3000` retorna 403 `Invalid CORS request`, apesar de `ALLOWED_ORIGINS=http://localhost:3000` no backend. GET público com Origin retorna 200, mas sem `Access-Control-Allow-Origin`. | `runtime-cors.log` |
| CORS, origem externa | Preflight de `https://audit-invalid.example` retorna 403, sem liberação observada. | `runtime-http.log` |
| Volume isolado | DB monta `dashboard_postgres_teste_data` em `/var/lib/postgresql/data`; não usa `dashboard_postgres_data`. | `runtime-stack-inicial.log` |
| Histórico V01 | SELECT restrito retornou uma linha: `V01`, `V01_CRIA_ESTRUTURA_INICIAL.sql`, aplicado em `2026-11-11 22:52:30.562224+00`. Não reaplicado. | `runtime-db.log` |
| Inicialização SQL | Fonte configura `spring.sql.init.mode=never` e `ddl-auto=validate`. Sem Flyway/Liquibase no POM e sem executor automático identificado no Java principal. Startup original registra JPA/Tomcat/AplicacaoFinanceira iniciados. | `runtime-static.log`, `runtime-startup.log` |
| TypeScript | **APROVADO:** `node node_modules/typescript/bin/tsc --noEmit --incremental false`, exit 0. | `runtime-typescript.log` |
| Maven existente offline | **67 executados aprovados**, 0 falhas, 0 erros; **10 integrações ignoradas**, não aprovadas. Total Surefire: 77, Skipped: 10; `BUILD SUCCESS`, exit 0. | `runtime-maven.log` |
| Build frontend local | **NÃO EXECUTADO:** 1189 MiB livres no host, auditoria/stack concorrentes. Não consumir memória adicional nem repetir imagem já construída pelo coordenador. | `runtime-static.log` |
| IntelliJ/dev/debug | Revisão estática consistente com overrides; nenhum modo alternativo exercitado. | `runtime-static.log` |

Evidências em `evidencias/`, prefixo `runtime-`.

## Achado concreto D-01 — CORS da origem declarada não funciona

**Severidade sugerida: média (funcional/integração).** Reproduzido duas vezes, por PowerShell e `curl.exe`. Não é evidência de abertura indevida de CORS: origem externa também foi rejeitada.

```powershell
curl.exe -sS -i -X OPTIONS http://127.0.0.1:8000/api/clientes -H 'Origin: http://localhost:3000' -H 'Access-Control-Request-Method: GET' -H 'Access-Control-Request-Headers: authorization'
```

Esperado conforme `ALLOWED_ORIGINS` e `ConfiguracaoSeguranca.configuracaoCors`: origem localhost aceita, método GET e header Authorization permitidos. Observado: HTTP 403, `Invalid CORS request`. GET `/api/saude` com mesma Origin responde 200 sem cabeçalho de liberação.

**Impacto:** cliente no navegador chamando API diretamente em porta 8000 não consegue usar origem declarada; modo de desenvolvimento direto precisa revisão. Proxy same-origin `/backend-api` respondeu normalmente aos GETs testados. Não afirmar bloqueio de todos os formulários: esta frente não os exerceu.

**Hipótese, não causa demonstrada:** conferir seleção/registro da `CorsConfigurationSource` na cadeia Spring Security e correspondência do artefato ativo com fontes. Bean está nomeado `configuracaoCors`; a cadeia usa `.cors(cors -> {})`, sem vinculação explícita. Nenhuma correção aplicada.

## Testes e limites

- Node 24.11.0, npm 11.6.1 e Java Temurin 21.0.12.1 disponíveis. `mvn` global ausente; Maven 3.9.11 já em cache usado diretamente em modo offline. Nenhum download executado.
- Maven terminou em 8.853 s. Avisos Mockito self-attach/Byte Buddy e CDS, sem falhas. Não houve inicialização do contexto de integração nem acesso desta suíte ao DB compartilhado.
- `IntegracaoBackendTest` depende de `TEST_DATABASE_URL`; README exige PostgreSQL descartável pré-preparado. Nenhuma configuração de banco separado seguro foi identificada nos artefatos de teste consultados. Variáveis `TEST_DATABASE_*` removidas apenas do subprocesso Maven para impedir acesso acidental ao DB compartilhado. Os 10 casos seguem **bloqueados para execução segura**, inclusive teste que cria trigger/função e testes com UPDATE/DELETE.
- `next.config.mjs` usa rewrite `/backend-api/:path*` para destino interno configurado no build; fallback local `http://localhost:8000`. `ignoreBuildErrors: true`: build, mesmo quando aprovado, não substitui a checagem TypeScript independente feita aqui.
- Container frontend não tem mounts: `.next` local não serve o container atual. Mesmo assim, build local dispensado por memória disponível baixa e concorrência. Docker build anterior apenas informado pelo coordenador; não reexecutado nem contabilizado como evidência nova desta frente.
- Health público e histórico V01 não provam correção de todos os endpoints, integridade completa do schema ou igualdade byte a byte das imagens com fontes. IDs das imagens ativos registrados; equivalência integral fonte/imagem não demonstrada.
- Ausência de executor automático confirmada **estaticamente no código/configuração consultados**, não por restart experimental. Varredura suplementar por runners/executores SQL não encontrou correspondências no Java principal. Não há garantia universal sobre mecanismos externos não auditados.

## Documentação e instruções

Consultados: plano existente da auditoria, `docker/README.md`, `backend/README.md`, Compose base/teste/dev/debug/local e `frontend/next.config.mjs`.

- Nenhum `AGENTS.md` interno encontrado; instruções globais aplicadas. `.specify` ausente: sem Spec Kit a continuar, nada inicializado. Pasta sem `.git`: sem commit/push.
- Dev mantém fonte original, volumes separados para dependências/`.next`, polling; portas padrão loopback 3001/8001/5433. Documentação informa Webpack explícito e rebuild para Java.
- Debug publica JDWP somente em `127.0.0.1:5005`, com `suspend=n`; não está ativo no runtime auditado.
- IntelliJ local exige JDK21, working directory `backend/`, V01 assistida e backend container parado antes da execução local. Override local coloca backend/frontend atrás do profile `container`.
- Base/dev compartilham volume original; documentação alerta não tratá-los como bancos independentes. Override teste usa volume externo isolado.
- IntelliJ, hot reload, attach remoto, troca de modo, restart e rebuild **não exercitados**; exigem janela própria. Nenhum comando operacional desses modos foi executado.

## Comandos executados relevantes

Na raiz, todos os comandos Compose usaram explicitamente:

```powershell
docker compose -p ahri-tech --env-file docker/.env -f docker/compose.yml -f docker/compose.teste.yml ps
```

Inspeção Docker restrita a nome, imagem/ID, estado/health, portas e mounts; inspeção de ambiente limitada na saída à chave não secreta `ALLOWED_ORIGINS`. Nunca exibidos `.env` ou Compose config completo.

Consulta DB (único SQL desta frente):

```powershell
$sql = "SELECT versao, arquivo, aplicado_em FROM public.historico_migrations WHERE versao = 'V01';"
$sql | docker compose -p ahri-tech --env-file docker/.env -f docker/compose.yml -f docker/compose.teste.yml exec -T db sh -c 'psql -X -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -P pager=off'
```

Dentro de `frontend/`:

```powershell
node node_modules/typescript/bin/tsc --noEmit --incremental false
```

Dentro de `backend/`, sem variáveis de integração no subprocesso:

```powershell
$env:TEST_DATABASE_URL = $null
$env:TEST_DATABASE_USERNAME = $null
$env:TEST_DATABASE_PASSWORD = $null
& 'C:/Users/Victor/.m2/wrapper/dists/apache-maven-3.9.11-bin/6mqf5t809d9geo83kj4ttckcbc/apache-maven-3.9.11/bin/mvn.cmd' -o -B test
```

## Disponibilidade final

Às **20:09:14 BRT**, três serviços continuam em execução, DB `healthy`, frontend/API/proxy HTTP **200**. Nenhum serviço parado/reiniciado/recriado; nenhum dado alterado por esta frente. Sem aprovação global de produção: CORS falhando, integração não executada e build frontend local não repetido.
