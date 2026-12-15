import { defineConfig, devices } from '@playwright/test';

/**
 * Playwright E2E preparado para rodar contra a stack Docker canônica do Dashboard.
 *
 * Pré-requisitos:
 * - Stack ativa com portas originais (frontend em http://localhost:3000 por padrão).
 * - Ex.: docker compose -p dashboard --env-file docker/.env -f docker/compose.yml up -d --build
 * - Usuário, cliente e serviço de catálogo existentes no ambiente.
 *
 * Variáveis úteis:
 * - E2E_BASE_URL: URL do frontend (default: http://localhost:3000)
 * - E2E_USER / E2E_PASSWORD: credenciais de login
 * - E2E_CLIENTE: nome (ou parte) do cliente a selecionar no orçamento
 * - E2E_SERVICO: nome (ou parte) do serviço de catálogo a adicionar
 */
export default defineConfig({
  testDir: './tests',
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 2 : 0,
  workers: 1,
  reporter: [['list'], ['html', { open: 'never', outputFolder: 'playwright-report' }]],
  outputDir: 'test-results',
  timeout: 60_000,
  expect: {
    timeout: 10_000,
  },
  use: {
    baseURL: process.env.E2E_BASE_URL || 'http://localhost:3000',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
    video: 'retain-on-failure',
    viewport: { width: 1280, height: 720 },
    locale: 'pt-BR',
  },
  projects: [
    {
      name: 'chromium',
      use: { ...devices['Desktop Chrome'] },
    },
  ],
});
