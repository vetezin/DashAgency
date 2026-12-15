import { expect, test } from '@playwright/test';

const E2E_USER = process.env.E2E_USER || 'admin';
const E2E_PASSWORD = process.env.E2E_PASSWORD || 'admin';
const E2E_CLIENTE = process.env.E2E_CLIENTE;
const E2E_SERVICO = process.env.E2E_SERVICO;

test.describe('Orçamentos - fluxo principal', () => {
  test('Login -> acesso a Orçamentos -> criação de orçamento com serviço e valor', async ({ page }) => {
    // 1) Login
    await page.goto('/login');
    await expect(page.getByRole('heading', { name: 'Bem-vindo de volta' })).toBeVisible();

    await page.locator('#identifier').fill(E2E_USER);
    await page.locator('#password').fill(E2E_PASSWORD);
    await page.getByRole('button', { name: /^Entrar$/ }).click();

    await page.waitForURL(/\/dashboard(\/.*)?$/, { timeout: 20_000 });
    await expect(page).not.toHaveURL(/\/login$/);

    // 2) Acesso a Orçamentos
    await page.goto('/dashboard/orcamentos');
    await expect(page).toHaveURL(/\/dashboard\/orcamentos/);
    await expect(page.getByRole('heading', { name: 'Orçamentos', exact: true })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Orçamentos comerciais' })).toBeVisible();

    // 3) Criação de orçamento
    await page.getByRole('button', { name: /Novo orçamento/i }).click();

    const dialog = page.getByRole('dialog', { name: /Novo orçamento/i });
    await expect(dialog).toBeVisible();

    const descricao = `Orçamento E2E ${Date.now()}`;
    await dialog.locator('#orcamento-descricao').fill(descricao);

    // Cliente (obrigatório)
    const clienteSelect = dialog.locator('#orcamento-cliente');
    await expect(clienteSelect).toBeVisible();
    const clienteOptions = clienteSelect.locator('option');
    if (E2E_CLIENTE) {
      const opcaoCliente = await clienteOptions.evaluateAll((opts, nome) => {
        const alvo = String(nome).toLowerCase();
        const encontrada = (opts as HTMLOptionElement[]).find(
          (o) => o.value && o.textContent?.toLowerCase().includes(alvo),
        );
        return encontrada ? encontrada.value : null;
      }, E2E_CLIENTE);
      expect(opcaoCliente, `Cliente não encontrado: ${E2E_CLIENTE}`).not.toBeNull();
      await clienteSelect.selectOption(String(opcaoCliente));
    } else {
      await expect
        .poll(async () => clienteOptions.count(), { message: 'Aguardando clientes disponíveis' })
        .toBeGreaterThan(1);
      const primeiroCliente = await clienteOptions.nth(1).getAttribute('value');
      expect(primeiroCliente).toBeTruthy();
      await clienteSelect.selectOption(String(primeiroCliente));
    }

    // Serviço do catálogo + valor (quantidade/valor unitário)
    const servicoSelect = dialog.locator('#orcamento-servico-novo');
    await expect(servicoSelect).toBeVisible();
    const servicoOptions = servicoSelect.locator('option');
    if (E2E_SERVICO) {
      const opcaoServico = await servicoOptions.evaluateAll((opts, nome) => {
        const alvo = String(nome).toLowerCase();
        const encontrada = (opts as HTMLOptionElement[]).find(
          (o) => o.value && o.textContent?.toLowerCase().includes(alvo),
        );
        return encontrada ? encontrada.value : null;
      }, E2E_SERVICO);
      expect(opcaoServico, `Serviço não encontrado: ${E2E_SERVICO}`).not.toBeNull();
      await servicoSelect.selectOption(String(opcaoServico));
    } else {
      await expect
        .poll(async () => servicoOptions.count(), { message: 'Aguardando serviços do catálogo' })
        .toBeGreaterThan(1);
      const primeiroServico = await servicoOptions.nth(1).getAttribute('value');
      expect(primeiroServico).toBeTruthy();
      await servicoSelect.selectOption(String(primeiroServico));
    }

    await dialog.getByRole('button', { name: /Adicionar serviço/i }).click();

    // Ao menos uma linha adicionada com valor unitário visível e quantidade editável
    const linhas = dialog.locator('table tbody tr');
    await expect(linhas).toHaveCount(1);
    const quantidadeInput = linhas.first().locator('input[id$="-quantidade"]');
    await expect(quantidadeInput).toBeVisible();
    await quantidadeInput.fill('2');

    // Valor unitário/subtotal exibidos (input de serviço e valor contemplados na composição)
    await expect(linhas.first()).toContainText('R$');

    // Submissão
    await dialog.getByRole('button', { name: /Criar orçamento/i }).click();

    // Resultado esperado: modal fechado e orçamento listado
    await expect(dialog).toBeHidden({ timeout: 20_000 });
    await expect(page.getByText(descricao)).toBeVisible({ timeout: 20_000 });
  });
});
