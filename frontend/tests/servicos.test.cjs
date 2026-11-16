const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const ts = require('typescript')
function load(file, dependencies = {}, document = { activeElement: { focus() {} } }) {
  const exports = {}
  const source = fs.readFileSync(path.join(__dirname, '..', file), 'utf8')
  vm.runInNewContext(ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText,
    { exports, require: key => dependencies[key], URLSearchParams, Error, document })
  return exports
}
function client(request) {
  assert.ok(fs.existsSync(path.join(__dirname, '../lib/servicos.ts')), 'cliente Serviços ainda ausente')
  return load('lib/servicos.ts', { './api': { apiRequest: request }, './pagination': load('lib/pagination.ts') })
}
function screen(perfil = 'proprietario', writes = {}) {
  let cursor = 0
  const slots = [], calls = [], effects = [], listeners = {}
  const document = { activeElement: null, addEventListener: (key, fn) => { listeners[key] = fn }, removeEventListener: key => { delete listeners[key] } }
  const nodes = new Map()
  function node(key) {
    if (!nodes.has(key)) nodes.set(key, { focus() { document.activeElement = this }, contains(target) { return target === this }, querySelectorAll: () => [], querySelector: () => null })
    return nodes.get(key)
  }
  let loading = false
  let resultado = { itens: [{ id: 7, nome: 'Consultoria', preco_base: '12.30', descricao: null, ativo: true }], size: 20, total_itens: 1, total_paginas: 1 }
  const react = {
    useLayoutEffect(fn, deps) { const i = cursor++; const prev = slots[i]; if (!prev || deps.some((v, j) => v !== prev.deps[j])) { prev?.cleanup?.(); slots[i] = { deps }; effects.push(() => { slots[i].cleanup = fn() }) } },
    useState(initial) { const i = cursor++; if (!(i in slots)) slots[i] = initial; return [slots[i], value => { slots[i] = typeof value === 'function' ? value(slots[i]) : value }] },
    useRef(initial) { const i = cursor++; if (!(i in slots)) slots[i] = { current: initial }; return slots[i] },
  }
  const jsx = (type, props) => ({ type, props })
  const deps = { react, 'react/jsx-runtime': { jsx, jsxs: jsx },
    '@/components/auth/dashboard-auth-guard': { useUsuarioAtual: () => ({ perfil }) },
    '@/components/dashboard/use-lista-paginada': { useBuscaDigitada: s => s, useListaPaginada: () => ({ resultado, pagina: 1, setPagina() {}, isLoading: loading, feedback: null, setFeedback() {}, recarregar: async () => { writes.reload?.(); loading = true } }) },
    '@/lib/api': { ApiError: Error }, '@/lib/masks': { formatCurrency: s => `R$ ${s}`, maskCurrency: v => `R$ ${String(v).replace(/\D/g, '')}`, currencyToNumber: v => Number(String(v).replace(/\D/g, '')) / 100 },
    '@/lib/servicos': { listarServicos() {}, criarServico: async d => { calls.push(d); return writes.save?.(d) }, atualizarServico: async () => {}, alterarStatusServico: async (...args) => { calls.push(args); return writes.status?.(...args) } },
  }
  for (const [file, names] of Object.entries({ cards: ['ContentCard'], layout: ['DashboardLayout'], buttons: ['Button'], 'data-table': ['DataTable', 'StatusBadge'], filters: ['FilterBar'], 'form-elements': ['Input', 'Textarea'], modal: ['Modal', 'ConfirmModal'], 'ui-states': ['LoadingState', 'ErrorState'] })) {
    deps[`@/components/dashboard/${file}`] = Object.fromEntries(names.map(n => [n, n]))
  }
  deps['@/components/dashboard/validated-form'] = { ValidatedForm: 'form' }
  const Page = load('app/dashboard/servicos/page.tsx', deps, document).default
  let tree
  function render() {
    cursor = 0; tree = Page()
    for (const type of ['div', 'h2']) for (const element of find(type)) {
      if (!element.props.ref) continue
      const target = node(element.props.role === 'dialog' ? element.props['aria-labelledby'] || element.props['aria-label'] : element.props.id || 'background')
      if (typeof element.props.ref === 'function') element.props.ref(target)
      else element.props.ref.current = target
    }
    effects.splice(0).forEach(effect => effect())
    return tree
  }
  function find(type) {
    const result = []
    function visit(node) { if (!node || typeof node !== 'object') return; if (node.type === type) result.push(node); for (const child of [node.props?.children].flat(Infinity)) visit(child) }
    visit(tree); return result
  }
  render()
  return { render, find, calls, document, listeners, node, finishReload() { loading = false; resultado = { ...resultado, itens: [] }; render() } }
}
test('membro não recebe cadastro, edição ou status', () => {
  const h = screen('membro')
  assert.equal(h.find('ContentCard')[0].props.action, undefined)
  assert.ok(h.find('DataTable')[0].props.columns.every(c => c.key !== 'actions'))
  assert.equal(h.find('Modal').length, 0)
  assert.equal(h.find('ConfirmModal').length, 0)
})
test('formulário impede duplo envio e conserva dados após falha', async () => {
  let reject
  const h = screen('proprietario', { save: () => new Promise((_, r) => { reject = r }) })
  h.find('ContentCard')[0].props.action.onClick(); h.render()
  h.find('Input').find(n => n.props.label === 'Nome').props.onChange({ target: { value: 'Consultoria' } })
  h.render()
  const form = h.find('form')[0]
  const event = { preventDefault() {}, currentTarget: h.node('servico-titulo') }
  const first = form.props.onSubmit(event)
  await form.props.onSubmit(event)
  assert.equal(h.calls.length, 1)
  reject(new Error('Falha ao salvar'))
  await first; h.render()
  assert.equal(h.find('Modal')[0].props.isOpen, true)
  assert.equal(h.find('Input').find(n => n.props.label === 'Nome').props.value, 'Consultoria')
  assert.ok(h.find('p').some(n => n.props.role === 'alert' && n.props.children === 'Falha ao salvar'))
  assert.equal(h.document.activeElement, h.node('servico-titulo'), 'falha mantém foco dentro do formulário')
})
test('status pede confirmação, impede duplicação e conserva alvo após falha', async () => {
  let reject
  const h = screen('administrador', { status: () => new Promise((_, r) => { reject = r }) })
  const row = h.find('DataTable')[0].props.columns.find(c => c.key === 'actions').render({ id: 7, nome: 'Consultoria', ativo: true })
  row.props.children[1].props.onClick(); h.render()
  const modal = h.find('ConfirmModal')[0]
  assert.equal(h.calls.length, 0)
  modal.props.onConfirm(); modal.props.onConfirm()
  assert.equal(h.calls.length, 1)
  reject(new Error('Status indisponível'))
  await new Promise(resolve => setImmediate(resolve)); h.render()
  assert.equal(h.find('ConfirmModal')[0].props.isOpen, true)
  assert.match(h.find('ConfirmModal')[0].props.message, /Status indisponível/)
  assert.equal(h.document.activeElement, h.node('Confirmar status do serviço'), 'falha mantém foco na confirmação')
})
for (const mode of ['form', 'status']) test(`${mode}: busy contém Tab e foco externo; sucesso devolve foco estável após reload`, async () => {
  let resolve
  const pending = () => new Promise(r => { resolve = r })
  const h = screen('administrador', { save: pending, status: pending })
  if (mode === 'form') h.find('ContentCard')[0].props.action.onClick()
  else h.find('DataTable')[0].props.columns.find(c => c.key === 'actions').render({ id: 7, nome: 'Consultoria', ativo: true }).props.children[1].props.onClick()
  h.render()
  const operation = mode === 'form' ? h.find('form')[0].props.onSubmit({ preventDefault() {}, currentTarget: h.node('servico-titulo') }) : h.find('ConfirmModal')[0].props.onConfirm()
  h.render()
  const dialog = h.find('div').find(n => n.props.role === 'dialog')
  assert.equal(dialog.props.tabIndex, -1)
  const container = h.node(mode === 'form' ? 'servico-titulo' : 'Confirmar status do serviço')
  assert.equal(h.document.activeElement, container, 'busy foca recipiente habilitado')
  let prevented = false
  dialog.props.onKeyDown({ key: 'Tab', shiftKey: false, currentTarget: container, preventDefault() { prevented = true } })
  assert.equal(prevented, true, 'Tab sem controles não escapa')
  const outside = h.node('outside'); outside.focus()
  h.listeners.focusin({ target: outside })
  assert.equal(h.document.activeElement, container, 'foco externo retorna ao diálogo')
  resolve({}); await operation; await new Promise(r => setImmediate(r)); h.render()
  const heading = h.node('servicos-listagem-titulo')
  assert.notEqual(h.document.activeElement, heading, 'não restaurar antes de completar reload')
  h.finishReload()
  assert.equal(h.document.activeElement, heading, 'destino estável após reload mesmo sem linha original')
})
const dados = { nome: '  Consultoria  ', descricao: '  Diagnóstico  ', preco_base: '12,30', ativo: true }
test('contratos de consulta, escrita e status sem DELETE', async () => {
  const calls = [], api = client(async (...args) => { calls.push(args); return { id: 7 } })
  await api.listarServicos('  site  ', 'inativo', 2, 50)
  await api.buscarServico(7)
  await api.criarServico(dados)
  await api.atualizarServico(7, dados)
  await api.alterarStatusServico(7, false)
  assert.equal(calls[0][0], '/servicos?busca=site&status=inativo&page=2&size=50')
  assert.equal(calls[1][0], '/servicos/7')
  assert.deepEqual(calls.slice(2).map(c => c[1].method), ['POST', 'PUT', 'PATCH'])
  assert.deepEqual(JSON.parse(calls[2][1].body), { nome: 'Consultoria', descricao: 'Diagnóstico', preco_base: '12.30', ativo: true })
  assert.equal(calls[4][0], '/servicos/7/status')
  assert.deepEqual(JSON.parse(calls[4][1].body), { ativo: false })
  await api.listarServicos()
  assert.equal(calls.at(-1)[0], '/servicos?status=todos&page=1&size=20')
})
test('listagem completa atravessa 100 registros e propaga falha sem retornar parcial', async () => {
  const calls = []
  let fail = false
  const api = client(async url => {
    const params = new URLSearchParams(url.split('?')[1]), page = Number(params.get('page'))
    calls.push(page)
    assert.equal(params.get('size'), '100')
    if (page === 2 && fail) throw new Error('Página indisponível')
    return { itens: Array.from({ length: page === 1 ? 100 : 5 }, (_, i) => ({ id: (page - 1) * 100 + i + 1 })), total_paginas: 2 }
  })
  const all = await api.listarServicosCompletos('site', 'ativo')
  assert.equal(all.length, 105)
  assert.equal(all[104].id, 105)
  assert.deepEqual(calls, [1, 2])
  fail = true
  await assert.rejects(api.listarServicosCompletos(), /Página indisponível/)
})
test('normaliza texto/preço e rejeita nome, atividade e valores fora do contrato antes de enviar', async () => {
  let count = 0
  const api = client(async () => { count++; return {} })
  await api.criarServico({ ...dados, descricao: '  ', preco_base: '9999999999.99' })
  await api.criarServico({ ...dados, preco_base: '0' })
  for (const invalid of [
    { nome: 'x' }, { nome: 'x'.repeat(151) }, { preco_base: '-1' }, { preco_base: '1.001' },
    { preco_base: '10000000000' }, { preco_base: '' }, { preco_base: 'NaN' }, { preco_base: '1e3' },
    { preco_base: '1.234,56' }, { ativo: 'true' },
  ]) await assert.rejects(api.criarServico({ ...dados, ...invalid }))
  await assert.rejects(api.alterarStatusServico(7, 'true'))
  assert.equal(count, 2)
})
