# E2E Playwright — Dashboard (Docker)

Projeto Playwright preparado para validação E2E do frontend contra a stack Docker canônica do Dashboard.

## Escopo do fluxo preparado

Script: `tests/orcamento-fluxo.spec.ts`

Fluxo coberto:
1. **Login** (`/login`) com `#identifier` e `#password`.
2. **Acesso a Orçamentos** (`/dashboard/orcamentos`).
3. **Criação de orçamento** via "Novo orçamento", preenchendo cliente, descrição, data, adição de serviço do catálogo e quantidade (com valor unitário/subtotal exibidos na composição), e submissão.

## Pré-requisitos (ambiente Docker)

- Stack Docker ativa usando **portas e serviços canônicos/originais** do projeto (sem containers paralelos ou portas ad-hoc).
- Exemplo (modo base, a partir da raiz do repositório):
  ```powershell
  docker compose -p dashboard --env-file docker/.env -f docker/compose.yml up -d --build
  ```
- Frontend acessível em `http://localhost:3000` (container `dashboard-frontend-1` no projeto padrão).
- Dados mínimos no ambiente: usuário válido para login, ao menos 1 cliente e ao menos 1 serviço ativo no catálogo.
- Qualquer atualização de código/config/dependências usada na validação deve estar refletida no Docker (rebuild/recreate conforme necessário), mantendo runtime e repositório alinhados.

## Instalação

Dentro de `frontend/tests-e2e`:
```powershell
npm ci
npx playwright install --with-deps chromium
```

## Execução

Com a stack Docker em execução:
```powershell
$env:E2E_BASE_URL = "http://localhost:3000"   # opcional, default canônico
$env:E2E_USER = "<usuario_ou_email>"
$env:E2E_PASSWORD = "<senha>"
$env:E2E_PROJETO_ID = "<id_do_projeto_ficticio>" # necessário para rodar o teste do Kanban
# opcionais: selecionar registros específicos
# $env:E2E_CLIENTE = "Nome do cliente"
# $env:E2E_SERVICO = "Nome do serviço"
npm test
```

Observações:
- Sem `E2E_CLIENTE`/`E2E_SERVICO`, o teste seleciona o primeiro cliente/serviço disponível.
- Evidências em falha: `test-results/` e relatório HTML em `playwright-report/`.
- Testes não devem apontar para staging/produção acidentalmente; use apenas o ambiente Docker autorizado.

## Estrutura

- `playwright.config.ts` — configuração (baseURL canônica, retries, reporters, traces/screenshots em falha).
- `tests/orcamento-fluxo.spec.ts` — fluxo Login → Orçamentos → Criação.
- `tests/projeto-detalhe.spec.ts` — alternância Lista/Kanban e criação, cancelamento e confirmação da exclusão de uma coluna personalizada sem erro de renderização.
- `package.json` — scripts (`test`, `test:headed`, `test:ui`, `test:report`, `install:browsers`).
