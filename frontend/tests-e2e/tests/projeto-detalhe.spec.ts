import { expect, test } from '@playwright/test'

test('abre o detalhe autenticado do projeto sem erro de renderização', async ({ page }) => {
  const { E2E_USER, E2E_PASSWORD, E2E_PROJETO_ID } = process.env
  test.skip(!E2E_USER || !E2E_PASSWORD || !E2E_PROJETO_ID, 'Configure E2E_USER, E2E_PASSWORD e E2E_PROJETO_ID.')
  const erros: string[] = []
  page.on('pageerror', erro => erros.push(erro.message))

  await page.goto('/login')
  await page.locator('#identifier').fill(E2E_USER!)
  await page.locator('#password').fill(E2E_PASSWORD!)
  await page.getByRole('button', { name: 'Entrar' }).click()
  await page.waitForURL('**/dashboard')

  await page.goto(`/dashboard/projetos/${E2E_PROJETO_ID}`)
  await expect(page.getByRole('button', { name: 'Editar Cadastro' })).toBeVisible()
  await page.getByRole('button', { name: 'Lista', exact: true }).click()
  await page.getByRole('button', { name: 'Kanban', exact: true }).click()
  await page.getByRole('button', { name: 'Colunas', exact: true }).click()
  const gerenciar = page.getByRole('dialog', { name: 'Gerenciar Colunas do Kanban' })
  const nome = `Revisão E2E ${Date.now()}`
  await expect(gerenciar.getByRole('button', { name: 'Criar', exact: true })).toBeDisabled()
  await gerenciar.getByPlaceholder('Ex: Em Revisão, Aguardando Cliente').fill(nome)
  await gerenciar.getByRole('button', { name: 'Criar', exact: true }).click()
  const coluna = gerenciar.getByRole('listitem').filter({ hasText: nome })
  await coluna.getByRole('button', { name: 'Excluir', exact: true }).click()
  await expect(gerenciar).toBeHidden()
  await page.keyboard.press('Escape')
  await expect(coluna).toBeVisible()
  await coluna.getByRole('button', { name: 'Excluir', exact: true }).click()
  await page.getByRole('button', { name: 'Excluir Coluna', exact: true }).click()
  await expect(gerenciar).toBeVisible()
  await expect(coluna).toHaveCount(0)
  expect(erros).toEqual([])
})
