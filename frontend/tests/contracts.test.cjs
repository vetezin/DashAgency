const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const ts = require('typescript')
const vm = require('node:vm')
function load(file, request) {
 const exports = {}
 const source = ts.transpileModule(fs.readFileSync(require('node:path').join(__dirname, '../lib/', file), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText
 vm.runInNewContext(source, { exports, require: () => ({ apiRequest: request }), URLSearchParams })
 return exports
}
for (const [file, fn, route] of [['clients.ts','listClients','clientes'],['projects.ts','listProjects','projetos'],['revenues.ts','listRevenues','receitas'],['expenses.ts','listExpenses','despesas']]) {
 test(`${route}: contrato e pagina portuguesa`, async () => {
  let called
  const api = load(file, async (path) => { called = path; return { itens: [{ id: 21 }], page: 2, size: 20, total_itens: 21, total_paginas: 2 } })
  const result = await api[fn]('teste', 'todos', ...(route === 'receitas' || route === 'despesas' ? ['', ''] : []), 2)
  assert.match(called, new RegExp(`^/${route}\\?`))
  const query = new URLSearchParams(called.split('?')[1])
  assert.equal(query.get('busca'), 'teste')
  assert.equal(query.get('page'), '2')
  assert.equal(query.get('size'), '20')
  assert.equal(query.has('pagina'), false)
  assert.equal(query.has('tamanho'), false)
  assert.equal(result.itens[0].id, 21)
 })
}
for (const [file, fn, args, route] of [['categories.ts', 'listarCategorias', ['x', 'receita', 'ativo', 2], 'categorias'], ['orcamentos.ts', 'listarOrcamentos', ['x', 'todos', '', '', 2], 'orcamentos']]) {
 test(`${route}: pagina e filtro completos`, async () => {
  let called
  const api = load(file, async (url) => { called = url; return { itens: [], page: 2 } })
  await api[fn](...args)
  assert.match(called, new RegExp(`^/${route}\\?`))
  const query = new URLSearchParams(called.split('?')[1])
  assert.equal(query.get('page'), '2')
  assert.equal(query.get('size'), '20')
  assert.equal(query.has('pagina'), false)
  assert.equal(query.has('tamanho'), false)
  assert.equal(query.get('busca'), 'x')
 })
}
test('alteracao envia ativo, nunca is_active', async () => {
 let options
 const api = load('clients.ts', async (_, init) => { options = init })
 await api.updateClientStatus(1, false)
 assert.deepEqual(JSON.parse(options.body), { ativo: false })
})
