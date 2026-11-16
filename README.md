# Dashboard Financeiro

SaaS financeiro para agências e empresas de marketing.

- Frontend: Next.js 16, TypeScript e Tailwind CSS.
- Backend: Java 21, Spring Boot 3.5, JPA e Spring Security.
- Banco: PostgreSQL 16. SQL versionado, aplicado de forma assistida, nunca no startup.
- Infraestrutura: Docker Compose centralizado em `docker/`.

## Fontes e execução

`backend/` e `frontend/` são as únicas fontes editáveis, inclusive no IntelliJ. `docker/` contém Dockerfiles e Compose, sem cópias do código ou esquema SQL.

Siga [docker/README.md](docker/README.md) para preparar credenciais, inventariar o banco, subir apenas o DB e aplicar a V01 **antes** de iniciar Java em banco vazio. Depois, escolha stack completa, frontend com hot reload, debug remoto Java ou Java local com PostgreSQL Docker.

Não execute `up` indiscriminadamente contra um volume existente. O projeto preserva `dashboard` e `dashboard_postgres_data`; desenvolvimento e modo base compartilham os mesmos dados. SQL legado V1–V10 não equivale ao esquema atual em português.

## Endereços

| Modo | Frontend | Backend | PostgreSQL no host |
| --- | --- | --- | --- |
| Base | http://localhost:3000 | http://localhost:8000 | localhost:5432 |
| Desenvolvimento | http://localhost:3001 | http://localhost:8001 | localhost:5433 |

Portas publicadas somente em `127.0.0.1`. API: `/api/saude`, `/docs` e `/openapi.json`. [Detalhes backend](backend/README.md). Os Compose antigos da raiz e overrides Java foram substituídos pelos arquivos canônicos de `docker/`.
