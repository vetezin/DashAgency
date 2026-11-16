# Task 4 — validação reproduzível

## Adendo 22:45 -03:00 — integração isolada APROVADA (não é E2E)
Com V03 autorizada no destino descartável: 15 integrações 15/0/0/0 (14.081s) e suíte 136/0/0/0 BUILD SUCCESS. Container removido, banco atual preservado. Ainda não é E2E: runtime E2E novo não criado, Playwright real não executado, mocks abaixo continuam frontend isolado. Evidências em `.superpowers/sdd/orcamentos-2026-11-11/isolated-validation-report.md`; autorização separada para banco atual/runtime/E2E permanece pendente.

## Adendo 22:28 -03:00 — integração isolada não é E2E
Autorização A executada parcialmente: V01+fixture+V02 passaram no PostgreSQL16 tmpfs novo. Quinze integrações habilitadas tiveram 15 erros de contexto por `usuarios.modo_escuro` ausente (V03 não autorizada), sem cenários aprovados; suíte completa interrompida. Container removido, banco atual preservado. Runtime E2E novo não criado, Playwright real não executado. Mocks abaixo continuam frontend isolado. Evidências em `.superpowers/sdd/orcamentos-2026-11-11/isolated-validation-report.md`; confirmar V03 somente no destino descartável antes de repetir integrações, e autorização separada para banco atual/runtime/E2E.

## Frontend isolado (não é E2E real)
Frontend existente em http://localhost:3001. Executar função abaixo por `playwright.browser_run_code_unsafe` (MCP). Intercepta TODO `/backend-api/api/**`; nunca encaminha ao backend. Token/empresa fictícios somente no navegador de teste. Não usar conta real. Nenhum runner instalado.

A remoção dos campos de data ou o retorno de Reativar deve fazer este cenário falhar.

```js
async (page) => {
  await page.unroute('**/backend-api/api/**');
  await page.addInitScript(() => localStorage.setItem('auth_token', 'task4-mock'));
  await page.route('**/backend-api/api/**', async route => {
    const path = new URL(route.request().url()).pathname;
    const user = { id: 1, name: 'Teste', role: 'admin', is_active: true, company: { id: 1, name: 'Empresa teste', status: 'active' } };
    const budget = { id: 1, company_id: 1, descricao: 'Cancelado teste', valor_total: '10.00', status: 'cancelado', data_emissao: '2026-11-11', data_validade: null, created_at: null, updated_at: null };
    await route.fulfill({ json: path.endsWith('/auth/me') ? user : path.includes('/orcamentos') ? [budget] : [] });
  });
  await page.goto('http://localhost:3001/dashboard/orcamentos');
  await page.getByText('Cancelado teste', { exact: true }).waitFor();
  await page.getByRole('button', { name: 'Novo orcamento', exact: true }).click();
  const checks = {
    emissao: await page.locator('#orcamento-emissao').count() === 1,
    validade: await page.getByLabel('Validade', { exact: true }).count() === 1,
    inicio: await page.getByLabel('Emissao de', { exact: true }).count() === 1,
    fim: await page.getByLabel('Emissao ate', { exact: true }).count() === 1,
    terminal: await page.getByRole('button', { name: 'Reativar', exact: true }).count() === 0,
  };
  if (Object.values(checks).some(value => !value)) throw new Error(JSON.stringify(checks));
  return checks;
}
```

## Roteiro complementar via MCP (isolado)
- Mock com rascunho/ativo/cancelado. Verificar Ativar/Cancelar/ausência de reativação; edição lista respectivamente 3/2/1 status.
- Preencher descrição 1/201 caracteres; valor zero/acima de 9999999999,99; emissão vazia; validade anterior. Salvar não pode emitir POST/PUT. Valor 0,01 e teto devem passar; máscara mantém duas casas.
- Período invertido: não emitir GET; mensagem visível, sem resultados antigos. Corrigir: GET com data_inicio/data_fim ISO, extremos inclusivos a comprovar na API real.
- Capturar POST/PUT de orçamento: datas civis iguais às preenchidas; validade vazia vira null. Empresa somente autenticada; nenhum seletor global.
- Receita nova: GET orcamentos status=all, sem restrição por status; selecionar vínculo e capturar POST com orcamento_id numérico. Sem vínculo: campo omitido. Edição: exibir ID somente leitura e PUT sem orcamento_id, inclusive quando existente.
- Simular 422/409/404/401/403 com detail; verificar mensagens e confirmação antes de DELETE. Atrasar resposta e clicar repetidamente: somente uma mutação pendente.
- Repetir viewport móvel e desktop; inspecionar console. Remover interceptadores/token fictício ao terminar.

## Atualização Task 5 — 2026-11-11
Nenhum cenário real executado nesta etapa. Inspeção somente leitura encontrou backend `ahri-tech-backend-1` exited (1), frontend 3000 ativo e banco persistente `dashboard_db` no volume `dashboard_postgres_teste_data`, host `127.0.0.1:15433`. Não iniciar `dashboard-db-1`: compartilha esse volume. V02 não aplicada nem estado de schema consultado. Autorização separada para banco descartável novo e para V02 no banco atual descrita em `relatorio-orcamentos.md`. Revisão final independente também pendente. Maven offline atual: 121 aprovados/15 integrações ignoradas; tsc exit 0. Mocks anteriores não mudam classificação deste roteiro.

## E2E real — BLOQUEADO
Somente após autorização específica para V02 e runtime disponibilizado pela sessão principal. Sem mocks, usar conta demo autorizada no proxy existente. Criar orçamento, editar, filtrar descrição/status/emissão inclusiva, transicionar, vincular receita parcelada, conferir vínculo em todas parcelas e edição preservada, DELETE vinculado 409 e exclusão sem dependência 204. Conferir isolamento de duas empresas e leitor 403; chamadas sem sessão 401. Não alterar dados existentes. Registrar IDs criados e limpar somente dados de teste autorizados. Não declarar estes passos executados enquanto API não estiver disponível.

## Execução real — 2026-11-12 (autorização B + E2E; detalhe completo em `.superpowers/sdd/orcamentos-2026-11-11/current-db-validation-report.md`)
Preflight aprovado (V01+V03 aplicadas, V02 ausente, schema conforme; backend exited(1) por falta da tabela `orcamentos`); backup `dashboard_db` 87.410 bytes, SHA-256 `9F7441D0…6AC132C` em `%TEMP%\opencode\dashboard_db_backup_antes_v02_20261111.sql`; V02 aplicada via `docker exec psql -v ON_ERROR_STOP=1` em transação única (BEGIN/COMMIT, INSERT 0 1), pós-verificação completa (tabela, checks, FK composta RESTRICT, índices, registro em `historico_migrations`); backend recriado com código local via `docker compose build backend` (Maven dentro da imagem, sem Maven no host) e `up -d backend`, health 200; frontend NÃO recriado.

**Frontend em execução está desatualizado** (imagem 00:30Z anterior ao código 01:07Z): sem filtros "Emissao de/ate" e sem campos "Emissao/Validade" no formulário — criação pela UI falha com 422 `não deve ser nulo`. Rebuild de frontend não autorizado nesta execução. Cenários de UI (datas, reativar, duplo-clique, mobile) ficam pendentes de rebuild autorizado.

API real (proxy `/backend-api/api`, sessão Bearer real, sem mocks) — contagens exatas:
- Criação/validação: 9/9 corretos (201 com datas ecoadas e validade vazia→null; 422 para validade anterior, emissão ausente, valor 0, valor acima do teto, descrição 1/201; 0,01 e 9999999999,99 passam).
- Filtros: 6/6 (status, busca, **extremos inclusivos de emissão comprovados**, período invertido 422 "Periodo de emissao invalido.", status=all sem restrição).
- Edição/transições: 7/7 (PUT 200 com validade→null; rascunho→ativo→cancelado 200; cancelado→rascunho e →ativo 409 "Transicao de status nao permitida."; PUT em cancelado 409).
- Erros: 404/401/409 conformes (id inexistente em GET/PUT/PATCH/DELETE; sem token/token inválido 401; DELETE vinculado 409 "Este orcamento possui receitas ou parcelas vinculadas…"; DELETE sem dependência 204).
- Receita parcelada vinculada: 201 em 3 parcelas com **orcamento_id propagado a todas** (grupo c047e0da), PUT sem orcamento_id **preserva** o vínculo, PUT com orcamento_id rejeitado 422 ("so pode ser definido na criacao"), vínculo a orçamento inexistente 422.
- Isolamento de duas empresas: lista da segunda empresa vazia, orçamento de outra empresa 404, criação própria visível somente nela (empresa 15 criada e depois removida na limpeza).
- 403 leitor: **não executado** — não existe conta `membro` nem endpoint para criá-la.

Limpeza: grupos de parcelas de teste excluídos antes dos orçamentos (FK RESTRICT), todos os orçamentos de teste (ids 1–6) excluídos, empresa/assinatura/usuario de teste (id 15) removidos por SQL condicionado a `empresa_id=15`. Estado final = pré-teste: orcamentos 0, receitas 9 (pré-existentes intactas, `orcamento_id` null), 14 empresas/usuarios; contas demo preservadas; containers db/frontend no estado anterior, backend em pé (health 200).

Anomalia em registros de teste: status de orçamentos de teste ids 3 e 5 mudou (01:50:55/01:51:05Z) sem requisição registrada desta execução; somente backend e psql conectados ao banco; impacto limitado a dados de teste já excluídos; investigar atividade concorrente (detalhe no relatório). Console do navegador: apenas 404 de `_vercel/insights/script.js` (pré-existente) e 422 esperado do teste de UI.
