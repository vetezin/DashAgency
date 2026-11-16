const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const ts = require('typescript')
const tick = () => new Promise(resolve => setImmediate(resolve))
function harness(file, extra = {}, appended = '', document = {}) {
  let cursor = 0, tree, dirty = false
  const slots = [], effects = [], listeners = {}, nodes = new Map()
  document = Object.assign({ body: { style: {} }, activeElement: null, addEventListener(k, f) { listeners[k] = f }, removeEventListener(k) { delete listeners[k] } }, document)
  const react = {
    useState(initial) { const i = cursor++; if (!(i in slots)) slots[i] = initial; return [slots[i], value => { const next = typeof value === 'function' ? value(slots[i]) : value; dirty ||= next !== slots[i]; slots[i] = next }] },
    useRef(initial) { const i = cursor++; return slots[i] ||= { current: initial } },
    useCallback(fn, deps) { const i = cursor++; if (!slots[i] || deps.some((v,j) => v !== slots[i].deps[j])) slots[i] = { deps, fn }; return slots[i].fn },
    useId() { const i = cursor++; return `id-${i}` },
    useEffect(fn, deps) { const i = cursor++; if (!slots[i] || deps.some((v,j) => v !== slots[i].deps[j])) { slots[i]?.cleanup?.(); slots[i] = { deps }; effects.push(() => { slots[i].cleanup = fn() }) } },
  }
  const jsx = (type, props, key) => ({ type, props, key })
  const deps = { react, 'react/jsx-runtime': { jsx, jsxs: jsx }, 'next/navigation': { useRouter: () => ({ replace() {} }) }, 'lucide-react': { Trash2: 'Trash2' }, ...extra }
  for (const [name, exports] of Object.entries({ cards: ['ContentCard'], buttons: ['Button'], filters: ['FilterBar'], 'data-table': ['DataTable'], 'form-elements': ['Input','Select','Textarea'], modal: ['Modal'], 'ui-states': ['ErrorState','LoadingState','EmptyState'], 'page-components': ['InfoRow'] })) {
    deps[`@/components/dashboard/${name}`] ||= Object.fromEntries(exports.map(n => [n,n]))
    deps[`./${name}`] ||= deps[`@/components/dashboard/${name}`]
  }
  const exports = {}
  vm.runInNewContext(ts.transpileModule(fs.readFileSync(process.env.T5_BEFORE ? path.join(__dirname, '../../.superpowers/sdd/2026-11-12-superadmin/task-5-fix-1-before/frontend', file) : path.join(__dirname,'..',file),'utf8') + appended, { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText, { exports, require: key => deps[key] || {}, document, window: { addEventListener: document.addEventListener, removeEventListener: document.removeEventListener }, URLSearchParams, Error, localStorage: { removeItem() { throw Error('token must survive') } } })
  function find(type) { const result = []; function visit(n) { if (!n || typeof n !== 'object') return; if (n.type === type) result.push(n); for (const c of [n.props?.children].flat(Infinity)) visit(c) } visit(tree); return result }
  let component, props
  function render() {
    do { dirty = false; cursor = 0; tree = component(props)
      for (const n of find('div')) if (n.props.ref) { const key = n.props.role || 'div'; if (!nodes.has(key)) nodes.set(key, { focus() { document.activeElement = this }, querySelectorAll: () => [], contains: target => target === nodes.get(key) }); n.props.ref.current = nodes.get(key) }
      effects.splice(0).forEach(fn => fn())
    } while (dirty)
    return tree
  }
  return { exports, find, listeners, document, nodes, render, mount(fn, p = {}) { component = fn; props = p; return render() }, unmount() { slots.forEach(s => s?.cleanup?.()) }, get value() { return tree } }
}
class ApiError extends Error { constructor(status, message = 'falha', codigo) { super(message); this.status = status; this.codigo = codigo } }
function library(request = async () => ({})) { return harness('lib/platform-administration.ts', { './api': { apiRequest: request }, './auth-types': { temPermissaoPlataforma: u => u?.plataforma === true }, './pagination': {} }).exports }
function administration(request) { const lib = library(); return harness('components/dashboard/platform-administration.tsx', { '@/lib/api': { ApiError, apiRequest: request }, '@/lib/auth-types': { temPermissaoPlataforma: u => u?.plataforma === true }, '@/lib/platform-administration': lib, '@/lib/pagination': { paginaValida: p => p } }) }

async function cenarioFix2(event, outcome) {
  const pending = []
  const context = administration(() => new Promise((resolve, reject) => pending.push({ resolve, reject })))
  context.mount(context.exports.useContextoPlataforma)
  pending.shift().resolve({ plataforma: true }); await tick(); context.render()
  const page = harness('app/dashboard/configuracoes/page.tsx', { '@/components/dashboard/platform-administration': { useContextoPlataforma: () => context.value, PlatformAdministration: 'PlatformAdministration' } })
  page.mount(page.exports.default)
  page.find('button').find(n => JSON.stringify(n.props.children).includes('Administra')).props.onClick()
  context.render(); pending.shift().resolve({ plataforma: true }); await tick(); context.render(); page.render()
  const admin = administration(async () => ({}))
  admin.mount(admin.exports.PlatformAdministration, page.find('PlatformAdministration')[0].props)
  admin.find('Button').find(n => n.props.id === 'aba-assinaturas').props.onClick()
  context.render(); pending.shift().resolve({ plataforma: true }); await tick(); context.render(); page.render()
  let posts = 0
  const lib = library(async (url, options) => { if (options && options.method === 'POST') posts++; return target })
  const subscriptions = harness('components/dashboard/platform-subscriptions.tsx', { '@/lib/platform-administration': lib, './platform-administration': { useListagemPlataforma: () => ({ itens: [target], carregando: false, recarregar() {} }) } }, '\nexports.TestModal = ModalComando')
  const modal = harness('components/dashboard/platform-subscriptions.tsx', { '@/lib/platform-administration': lib, './platform-administration': {} }, '\nexports.TestModal = ModalComando')
  const dialog = harness('components/dashboard/modal.tsx')
  const children = h => { const all = []; const visit = n => { if (!n || typeof n !== 'object') return; all.push(n); [n.props?.children].flat(Infinity).forEach(visit) }; visit(h.value); return all }
  const sync = () => {
    const section = page.find('PlatformAdministration')[0]
    if (!section) { modal.unmount(); dialog.unmount(); return }
    admin.mount(admin.exports.PlatformAdministration, section.props)
    const props = children(admin).find(n => typeof n.type !== 'string' && n.props?.apresentacaoAtiva !== undefined)?.props || {}
    subscriptions.mount(subscriptions.exports.PlatformSubscriptions, props)
    const modalProps = children(subscriptions).find(n => n.props?.comando)?.props
    if (modalProps) { modal.mount(modal.exports.TestModal, modalProps); dialog.mount(dialog.exports.Modal, modal.find('Modal')[0].props) }
  }
  subscriptions.mount(subscriptions.exports.PlatformSubscriptions, {})
  subscriptions.find('DataTable')[0].props.columns.find(c => c.key === 'acoes').render(target).props.children[0].props.onClick()
  const trigger = { focus() { dialog.document.activeElement = this } }
  dialog.document.activeElement = trigger
  sync()
  assert.equal(typeof dialog.listeners.keydown, 'function', `${event}/${outcome}: dialog aberto deve conter Tab`)
  if (event === 'focus') context.listeners.focus()
  else admin.find('Button').find(n => n.props.id === 'aba-assinaturas').props.onClick()
  context.render(); page.render(); sync()
  assert.equal(dialog.listeners.keydown, undefined, `${event}/${outcome}: dialog oculto deve liberar Tab`)
  assert.equal(dialog.listeners.focusin, undefined, `${event}/${outcome}: dialog oculto deve liberar contenção de foco`)
  assert.notEqual(dialog.document.body.style.overflow, 'hidden', `${event}/${outcome}: dialog oculto deve liberar rolagem`)
  assert.notEqual(dialog.document.activeElement, dialog.nodes.get('dialog'), `${event}/${outcome}: foco não pode rester preso no dialog oculto`)
  assert.equal(modal.find('Modal')[0].props.isOpen, false, `${event}/${outcome}: dialog deve estar fechado durante a revalidação`)
  modal.find('Textarea')[0].props.onChange({ target: { value: 'justificativa' } }); modal.render()
  modal.find('Button').find(n => n.props.children === 'Confirmar ação').props.onClick(); await tick()
  assert.equal(posts, 0, `${event}/${outcome}: contexto incerto não pode autorizar comando`)
  const request = pending.shift()
  if (outcome === 'error') request.reject(new ApiError(500))
  else request.resolve({ plataforma: outcome === 'success' })
  await tick(); context.render(); page.render(); sync()
  assert.equal(typeof dialog.listeners.keydown, outcome === 'success' ? 'function' : 'undefined', `${event}/${outcome}: listeners devem seguir o desfecho`)
  if (outcome === 'success') assert.equal(dialog.document.activeElement, dialog.nodes.get('dialog'), `${event}/${outcome}: dialog reaberto deve receber foco`)
  else assert.notEqual(dialog.document.activeElement, dialog.nodes.get('dialog'), `${event}/${outcome}: dialog não pode reabrir sem permissão`)
  context.unmount(); page.unmount(); admin.unmount(); subscriptions.unmount(); modal.unmount(); dialog.unmount()
}

for (const event of ['focus', 'navigation']) {
  for (const outcome of ['success', 'error', 'denied']) {
    test(`fix2 modal aberto suspende listeners e foco; ${event}/${outcome}`, () => cenarioFix2(event, outcome))
  }
}

test('P2.1 contexto renova ao foco e revogação; resposta obsoleta não restaura permissão', async () => {
  const pending = []; const h = administration(() => new Promise(resolve => pending.push(resolve)))
  h.mount(h.exports.useContextoPlataforma); pending.shift()({ plataforma: true }); await tick(); h.render()
  assert.equal(h.value.permitido, true)
  assert.equal(typeof h.listeners.focus, 'function')
  h.listeners.focus(); h.render(); assert.equal(h.value.permitido, false)
  const old = pending.shift(); h.value.revogar(); h.render(); assert.equal(pending.length, 1)
  old({ plataforma: true }); await tick(); h.render(); assert.equal(h.value.permitido, false)
  pending.shift()({ plataforma: false }); await tick(); h.render(); assert.equal(h.value.negado, true)
  h.unmount(); assert.equal(h.listeners.focus, undefined)
})

test('P2.8 erro de contexto é recuperável e distinto de negação', async () => {
  let fail = true
  const h = administration(async () => { if (fail) throw new ApiError(500); return { plataforma: true } })
  h.mount(h.exports.useContextoPlataforma); await tick(); h.render()
  assert.equal(h.value.negado, false); assert.ok(h.value.erro); assert.equal(h.value.permitido, false)
  fail = false; h.value.recarregar(); h.render(); await tick(); h.render()
  assert.equal(h.value.erro, null); assert.equal(h.value.permitido, true)
})
test('P2.5 modal nomeado contém foco, trata Tab/Escape e restaura disparador', () => {
  let closed = 0
  const h = harness('components/dashboard/modal.tsx')
  const trigger = { focus() { h.document.activeElement = this } }
  h.document.activeElement = trigger
  h.mount(h.exports.Modal, { isOpen: true, title: 'Suspender', descricao: 'Empresa', onClose() { closed++ } })
  const dialog = h.find('div').find(n => n.props.role === 'dialog')
  assert.ok(dialog); assert.equal(dialog.props['aria-modal'], true)
  assert.ok(h.find('h2').some(n => n.props.id === dialog.props['aria-labelledby']))
  assert.ok(h.find('p').some(n => n.props.id === dialog.props['aria-describedby']))
  assert.equal(h.document.activeElement, h.nodes.get('dialog'))
  let prevented = false
  h.listeners.keydown({ key: 'Tab', preventDefault() { prevented = true } }); assert.equal(prevented, true)
  const first = { getAttribute() {}, focus() { h.document.activeElement = this } }, last = { getAttribute() {}, focus() { h.document.activeElement = this } }
  h.nodes.get('dialog').querySelectorAll = () => [first,last]
  h.document.activeElement = last; h.listeners.keydown({ key: 'Tab', preventDefault() {} }); assert.equal(h.document.activeElement, first)
  h.listeners.keydown({ key: 'Tab', shiftKey: true, preventDefault() {} }); assert.equal(h.document.activeElement, last)
  h.listeners.keydown({ key: 'Escape' }); assert.equal(closed, 1)
  h.find('div').find(n => n.props.className === 'absolute inset-0 bg-black/60').props.onClick()
  h.find('button')[0].props.onClick(); assert.equal(closed, 3)
  assert.ok(h.find('button').some(n => n.props['aria-label'] === 'Fechar modal'))
  h.unmount(); assert.equal(h.document.activeElement, trigger)
})
test('P2.7 hook desabilitado invalida consulta pendente e oculta resultados', async () => {
  const pending = []; const h = administration(async () => ({}))
  const load = () => new Promise(resolve => pending.push(resolve))
  let enabled = true
  h.mount(() => h.exports.useListagemPlataforma(load, 'filtros', undefined, enabled))
  enabled = false; h.render(); assert.equal(pending.length, 1)
  pending.shift()({ itens: [target], total_paginas: 1 }); await tick(); h.render()
  assert.equal(h.value.itens.length, 0); assert.equal(h.value.carregando, false)
  enabled = true; h.render(); assert.equal(pending.length, 1)
})
test('P2.7 telas suspendem IDs/período inválidos e não exibem tabela acionável', () => {
  for (const file of ['platform-subscriptions', 'platform-audit']) {
    const calls = []
    const h = harness(`components/dashboard/${file}.tsx`, { '@/lib/platform-administration': library(), './platform-administration': { CampoInstante: 'CampoInstante', useListagemPlataforma(load, filters, denied, enabled = true) { calls.push(enabled); return { itens: [target], carregando: false } } } })
    h.mount(file === 'platform-audit' ? h.exports.PlatformAudit : h.exports.PlatformSubscriptions)
    assert.equal(h.find('DataTable').length, 1)
    if (file === 'platform-audit') h.find('input').find(n => n.props.id === 'auditoria-empresa').props.onChange({ target: { value: '-1' } })
    else h.find('FilterBar')[0].props.onSearchChange('-1')
    h.render(); assert.equal(calls.at(-1), false); assert.equal(h.find('DataTable').length, 0)
    if (file !== 'platform-audit') continue
    h.find('input').find(n => n.props.id === 'auditoria-empresa').props.onChange({ target: { value: '' } })
    h.find('CampoInstante').find(n => n.props.id === 'auditoria-inicio').props.aoMudar('2099-02-01T00:00','00:00')
    h.find('CampoInstante').find(n => n.props.id === 'auditoria-fim').props.aoMudar('2099-01-01T00:00','00:00')
    h.render(); assert.equal(calls.at(-1), false); assert.equal(h.find('DataTable').length, 0)
  }
})
test('P2.1/8 Configurações revalida entrada e exibe retry de contexto indisponível', () => {
  let calls = 0
  const context = { permitido: true, negado: false, carregando: false, erro: null, recarregar() { calls++ }, revogar() {} }
  const h = harness('app/dashboard/configuracoes/page.tsx', { '@/components/dashboard/platform-administration': { useContextoPlataforma: () => context, PlatformAdministration: 'PlatformAdministration' } })
  h.mount(h.exports.default)
  h.find('button').find(n => JSON.stringify(n.props.children).includes('Administra')).props.onClick(); h.render()
  assert.equal(calls, 1); assert.equal(h.find('PlatformAdministration').length, 1)
  context.erro = 'Indisponivel'; context.permitido = false; h.render()
  assert.equal(h.find('PlatformAdministration').length, 0)
  h.find('Button').find(n => n.props.children === 'Tentar novamente').props.onClick(); assert.equal(calls, 2)
})
test('P2.1 navegação de subseção solicita revalidação', () => {
  const h = administration(async () => ({})); let count = 0
  h.mount(h.exports.PlatformAdministration, { aoRevalidar() { count++ } })
  h.find('Button').find(n => n.props.id === 'aba-assinaturas').props.onClick(); h.render()
  assert.equal(count, 1); assert.equal(h.find('Button').find(n => n.props.id === 'aba-assinaturas').props['aria-selected'], true)
})
const target = { id: 7, empresa_id: 2, empresa_nome: 'Empresa', empresa_status: 'inativo', plano_codigo: 'A', status: 'ativo', inicia_em: '2020-01-01T00:00:00Z', expira_em: '2021-01-01T00:00:00Z', versao: 1 }
function command(request, action = 'suspender') {
  const lib = library(request)
  const callbacks = { close: 0, done: 0, denied: 0 }
  const h = harness('components/dashboard/platform-subscriptions.tsx', { '@/lib/platform-administration': lib, './platform-administration': { CampoInstante: 'CampoInstante' } }, '\nexports.TestModal = ModalComando')
  h.mount(h.exports.TestModal, { comando: { assinatura: target, acao: action }, aoFechar() { callbacks.close++ }, aoConcluir() { callbacks.done++ }, aoPerderPermissao() { callbacks.denied++ }, aoEncerrarSessao() {} })
  h.find('Textarea')[0].props.onChange({ target: { value: 'justificativa' } }); h.render()
  return Object.assign(h, { callbacks, confirm: () => h.find('Button').find(n => n.props.children === 'Confirmar ação').props.onClick() })
}
test('P2.2 409 busca detalhe e exige nova confirma��o com vers�o atual; a��o obsoleta bloqueada', async () => {
  const calls = []; let current = { ...target, versao: 2 }
  const h = command(async (url, options) => { calls.push([url,options]); if (options && calls.filter(c => c[1]).length === 1) throw new ApiError(409); return current })
  await h.confirm(); h.render()
  assert.equal(calls.length, 2); assert.equal(calls[1][0], '/administracao/assinaturas/7'); assert.equal(calls[1][1], undefined)
  assert.ok(h.find('InfoRow').some(n => n.props.value === 'v2'))
  await h.confirm(); assert.equal(JSON.parse(calls[2][1].body).versao, 2)
  const blocked = command(async (url, options) => { if (options) throw new ApiError(409); return { ...target, status: 'cancelado', versao: 3 } })
  await blocked.confirm(); blocked.render()
  assert.equal(blocked.find('Button').find(n => n.props.children === 'Confirmar ação').props.disabled, true)
})
test('P2.2 falha no GET bloqueia versão antiga; 403 renova permissão sem POST repetido', async () => {
  for (const status of [500,403]) {
    let count = 0
    const h = command(async (url, options) => { count++; throw new ApiError(options ? 409 : status) })
    await h.confirm(); h.render(); assert.equal(count, 2)
    await h.confirm(); assert.equal(count, 2)
    if (status === 403) assert.equal(h.callbacks.denied, 1)
    else assert.equal(h.find('Button').find(n => n.props.children === 'Confirmar ação').props.disabled, true)
  }
})
test('P2.3 envio duplicado no mesmo render produz s� um POST', async () => {
  let resolve, count = 0
  const h = command(() => { count++; return new Promise(r => { resolve = r }) })
  const first = h.confirm(); const second = h.confirm(); assert.equal(count, 1)
  resolve(target); await Promise.all([first,second]); assert.equal(h.callbacks.done, 1)
})
test('P2.4 fechamento bloqueado durante POST e conclus�o desmontada ignorada', async () => {
  let resolve
  const h = command(() => new Promise(r => { resolve = r }))
  const first = h.confirm(); h.render(); h.find('Modal')[0].props.onClose(); assert.equal(h.callbacks.close, 0)
  h.unmount(); resolve(target); await first; assert.equal(h.callbacks.done, 0)
})
test('P2.6 confirma��o n�o promete acesso para empresa inativa; in�cio preservado e condi��es temporais', () => {
  const h = command(async () => target, 'ativar')
  const text = JSON.stringify(h.value)
  assert.doesNotMatch(text, /empresa ganha acesso/)
  assert.match(text, /inicio existente/); assert.match(text, /situacao da empresa/)
  const extension = command(async () => target, 'validade')
  assert.doesNotMatch(JSON.stringify(extension.value), /restabelece o acesso da empresa/)
  assert.match(JSON.stringify(extension.value), /inicio/)
})

