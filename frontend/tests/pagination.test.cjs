const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const ts = require('typescript')
const vm = require('node:vm')
const path = require('node:path')
function moduleFrom(file, dependencies = {}) {
 const exports = {}
 const code = ts.transpileModule(fs.readFileSync(path.join(__dirname, '..', file), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText
 vm.runInNewContext(code, { exports, require: (key) => dependencies[key], window: { setTimeout, clearTimeout } })
 return exports
}
const pagination = moduleFrom('lib/pagination.ts')
test('combos carregam paginas seguintes e registro alem dos 20 primeiros', async () => {
 const chamadas = []
 const itens = await pagination.carregarTodasPaginas(async (pagina) => {
  chamadas.push(pagina)
  return { itens: pagina === 1 ? Array.from({ length: 20 }, (_, id) => ({ id: id + 1 })) : [{ id: 21 }], total_paginas: 2 }
 })
 assert.deepEqual(chamadas, [1, 2])
 assert.equal(itens.length, 21)
 assert.equal(itens[20].id, 21)
})
test('exclusao ultimo item corrige pagina sem ir a zero', () => {
 assert.equal(pagination.paginaValida(3, 2), 2)
 assert.equal(pagination.paginaValida(1, 0), 1)
})

// Small hook harness: exercises effects/state and real asynchronous responses without a DOM dependency.
function harness() {
 let cursor = 0, slots = [], pending = [], renderFn
 const react = {
  useState(initial) { const i = cursor++; if (!(i in slots)) slots[i] = initial; return [slots[i], (value) => { slots[i] = typeof value === 'function' ? value(slots[i]) : value }] },
  useRef(initial) { const i = cursor++; if (!(i in slots)) slots[i] = { current: initial }; return slots[i] },
  useCallback(fn) { cursor++; return fn },
  useEffect(fn, deps) { const i = cursor++; const prev = slots[i]; if (!prev || deps.some((v, j) => v !== prev.deps[j])) { prev?.cleanup?.(); slots[i] = { deps }; pending.push(() => { slots[i].cleanup = fn() }) } },
 }
 const hooks = moduleFrom('components/dashboard/use-lista-paginada.ts', { react, '@/lib/api': { ApiError: Error }, '@/lib/pagination': pagination })
 return { hooks, render(fn) { renderFn = fn || renderFn; cursor = 0; const result = renderFn(); pending.splice(0).forEach((effect) => effect()); return result } }
}
const flush = () => new Promise((resolve) => setImmediate(resolve))
function page(pagina, id = pagina) { return { itens: [{ id }], page: pagina, size: 20, total_itens: 41, total_paginas: 3, totais: { total: '999.99', recebido: '100.00' } } }
test('primeira consulta imediata, aggregate completo e resposta obsoleta ignorada', async () => {
 const h = harness(), resolvers = []
 let filtros = 'inicial'
 const load = (pagina) => new Promise((resolve) => resolvers.push({ pagina, resolve }))
 let result = h.render(() => h.hooks.useListaPaginada(load, filtros))
 assert.equal(resolvers.length, 1, 'primeira consulta nao deve aguardar debounce')
 filtros = 'nova busca'
 result = h.render()
 assert.equal(resolvers.length, 2)
 resolvers[1].resolve(page(1, 21)); await flush()
 resolvers[0].resolve(page(1, 1)); await flush()
 result = h.render()
 assert.equal(result.resultado.itens[0].id, 21)
 assert.equal(result.resultado.totais.total, '999.99')
})
test('mudanca de filtro volta pagina 1; exclusao recarrega ultima pagina valida', async () => {
 const h = harness(), requests = []
 let filtros = 'todos', total = 3
 const load = async (pagina) => { requests.push(pagina); return { ...page(pagina), total_paginas: total } }
 let state = h.render(() => h.hooks.useListaPaginada(load, filtros)); await flush()
 state.setPagina(3); state = h.render(); await flush(); state = h.render()
 assert.equal(state.pagina, 3)
 total = 2; await state.recarregar(); state = h.render(); await flush(); state = h.render(); await flush(); state = h.render()
 assert.equal(state.pagina, 2)
 const antes = requests.length
 filtros = 'ativo'; state = h.render(); await flush(); state = h.render(); await flush()
 assert.equal(requests.length - antes, 1, 'reset de filtro faz uma consulta, nao duas')
 assert.equal(state.pagina, 1)
 assert.equal(requests.at(-1), 1)
})
test('correcao de ultima pagina mantem skeleton ate resposta valida', async () => {
 const h = harness(), resolvers = []
 const load = (pagina) => new Promise(resolve => resolvers.push({ pagina, resolve }))
 let state = h.render(() => h.hooks.useListaPaginada(load, 'todos'))
 resolvers.shift().resolve(page(1)); await flush(); state = h.render()
 state.setPagina(3); state = h.render()
 resolvers.shift().resolve(page(3)); await flush(); state = h.render()
 await state.recarregar(); state = h.render()
 resolvers.shift().resolve({ ...page(3), itens: [], total_paginas: 2 }); await flush()
 state = h.render()
 assert.equal(state.pagina, 2)
 assert.equal(state.isLoading, true, 'nao mostrar dados antigos no render corretivo')
 resolvers.shift().resolve({ ...page(2), total_paginas: 2 }); await flush(); state = h.render()
 assert.equal(state.isLoading, false)
 assert.equal(state.resultado.page, 2)
})
test('falha em pagina ou filtro nao exibe itens e totais anteriores', async () => {
 const h = harness(); let falhar = false, filtros = 'todos'
 const load = async (pagina) => { if (falhar) throw new Error('Falha de rede'); return page(pagina) }
 let state = h.render(() => h.hooks.useListaPaginada(load, filtros)); await flush(); state = h.render()
 assert.equal(state.resultado.itens.length, 1)
 falhar = true; state.setPagina(2); state = h.render(); await flush(); state = h.render()
 assert.equal(state.resultado.itens.length, 0)
 assert.equal(state.resultado.totais, undefined)
 assert.equal(state.resultado.page, state.pagina)
 assert.equal(state.feedback, 'Falha de rede')
 falhar = false; await state.recarregar(); state = h.render(); await flush(); state = h.render()
 assert.equal(state.resultado.itens.length, 1)
 falhar = true; filtros = 'novo'; state = h.render(); state = h.render(); await flush(); state = h.render()
 assert.equal(state.resultado.itens.length, 0)
 assert.equal(state.resultado.total_itens, 0)
})
test('busca digitada tem debounce sem atrasar valor inicial', async () => {
 const h = harness(); let value = ''
 assert.equal(h.render(() => h.hooks.useBuscaDigitada(value)), '')
 value = 'cliente'; assert.equal(h.render(), '')
 await new Promise((resolve) => setTimeout(resolve, 270))
 assert.equal(h.render(), 'cliente')
})
