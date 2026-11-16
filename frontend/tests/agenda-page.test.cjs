const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const ts = require('typescript')
const vm = require('node:vm')
const path = require('node:path')
function tela(perfil = 'proprietario', criar = async p => ({ ...p, id: 8 }), compromissos = []) {
  const slots = [], effects = [], calls = []
  let cursor = 0, tree
  const timers = []
  const react = {
    useState(initial) { const i = cursor++; if (!(i in slots)) slots[i] = typeof initial === 'function' ? initial() : initial; return [slots[i], value => { slots[i] = typeof value === 'function' ? value(slots[i]) : value }] },
    useRef(initial) { const i = cursor++; if (!(i in slots)) slots[i] = { current: initial }; return slots[i] },
    useEffect(fn, deps) { const i = cursor++; if (!slots[i] || deps.some((v, j) => v !== slots[i].deps[j])) { slots[i]?.cleanup?.(); slots[i] = { deps }; effects.push(() => { slots[i].cleanup = fn() }) } },
  }
  const jsx = (type, props) => ({ type, props })
  const deps = {
    react, 'react/jsx-runtime': { jsx, jsxs: jsx },
    'lucide-react': {}, './agenda.module.css': { default: { passado: 'passado' } },
    '@/components/dashboard/layout': { DashboardLayout: 'Layout' },
    '@/components/dashboard/buttons': { Button: 'Button', IconButton: 'IconButton' },
    '@/components/ui/dialog': Object.fromEntries(['Dialog', 'DialogContent', 'DialogHeader', 'DialogTitle', 'DialogDescription'].map(n => [n, n])),
    '@/components/ui/popover': Object.fromEntries(['Popover', 'PopoverContent', 'PopoverTrigger'].map(n => [n, n])),
    '@/components/auth/dashboard-auth-guard': { useUsuarioAtual: () => perfil ? ({ perfil }) : null },
    '@/lib/api': { ApiError: Error },
    '@/lib/agenda-datas': { chaveData: d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`, diasCalendario: () => [new Date(2026, 10, 13), new Date(2026, 10, 14), new Date(2026, 10, 15)] },
    '@/lib/agenda': { tiposCompromisso: { geral: 'Geral' }, listarCompromissos: async () => compromissos, atualizarCompromisso: async (id, p) => { calls.push(p); return { ...p, id } }, criarCompromisso: p => { calls.push(p); return criar(p) } },
    '@/lib/clients': { listClientsCompletos: async () => [{ id: 1, nome: 'Cliente 1' }, { id: 2, nome: 'Cliente 2' }] },
    '@/lib/projects': { listProjectsCompletos: async () => [{ id: 10, cliente_id: 1, nome: 'Projeto 1' }, { id: 20, cliente_id: 2, nome: 'Projeto 2' }] },
  }
  const exports = {}
  const code = ts.transpileModule(fs.readFileSync(path.join(__dirname, '../app/dashboard/agenda/page.tsx'), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText
  let agora = new Date(2026, 10, 14, 12)
  class DataFixa extends Date { constructor(...args) { super(...(args.length ? args : [agora.getTime()])) } }
  vm.runInNewContext(code, { exports, require: key => deps[key], Date: DataFixa, AbortController, setTimeout: (fn, delay) => { timers.push({ fn, delay }); return timers.length }, clearTimeout() {}, window: { addEventListener() {}, removeEventListener() {} }, FormData: class { constructor(form) { this.form = form } get(key) { return this.form[key] } } })
  function render() { cursor = 0; tree = exports.default(); effects.splice(0).forEach(fn => fn()) }
  function find(type) {
    const items = []
    function visit(node) { if (!node || typeof node !== 'object') return; if (node.type === type) items.push(node); [node.props?.children].flat(Infinity).forEach(visit) }
    visit(tree); return items
  }
  render()
  return { render, find, calls, virarDia() { agora = new Date(2026, 10, 15, 0); timers.at(-1)?.fn(); render() }, async ready() { await new Promise(resolve => setImmediate(resolve)); render() }, abrirDia() { find('button').find(n => n.props['aria-current'] === 'date').props.onClick(); render() } }
}
test('virada do dia atualiza aparência e bloqueia criação sem recarregar página', async () => {
  const h = tela(); await h.ready(); h.virarDia()
  const dias = h.find('button').filter(n => n.props['aria-label']?.includes('compromissos'))
  assert.match(dias[1].props.className, /passado/)
  assert.equal(dias[2].props['aria-current'], 'date')
})
test('dia passado esmaecido continua consultável e não oferece criação', async () => {
  const h = tela(); await h.ready()
  const dias = h.find('button').filter(n => n.props['aria-label']?.includes('compromissos'))
  assert.match(dias[0].props.className, /passado/)
  assert.doesNotMatch(dias[1].props.className, /passado/)
  assert.doesNotMatch(dias[2].props.className, /passado/)
  assert.notEqual(dias[0].props.disabled, true)
  dias[0].props.onClick(); h.render()
  assert.equal(h.find('Button').some(n => n.props.children === 'Adicionar compromisso' && n.props.type !== 'submit'), false)
})
test('compromisso passado mantém edição e remoção sem permitir criação', async () => {
  const h = tela('proprietario', undefined, [{ id: 3, titulo: 'Anterior', data: '2026-11-13', tipo: 'geral', hora_inicio: '09:00', hora_fim: '10:00', dia_inteiro: false }]); await h.ready()
  h.find('button').find(n => n.props['aria-label']?.includes('compromissos')).props.onClick(); h.render()
  assert.equal(h.find('button').some(n => n.props.children?.includes?.('Adicionar compromisso neste dia')), false)
  assert.ok(h.find('IconButton').some(n => n.props['aria-label'] === 'Remover Anterior'))
  h.find('Button').find(n => n.props.children === 'Editar').props.onClick(); h.render()
  assert.equal(h.find('Dialog')[0].props.open, true)
  assert.equal(h.find('input').find(n => n.props.name === 'data').props.min, undefined)
  await h.find('form')[0].props.onSubmit({ preventDefault() {}, currentTarget: { titulo: 'Anterior editado', data: '2026-11-13', inicio: '09:00', fim: '10:00', tipo: 'geral' } })
  assert.equal(h.calls.length, 1)
})
test('criação impede data passada mesmo alterando formulário', async () => {
  const h = tela(); await h.ready(); h.abrirDia()
  h.find('Button').find(n => n.props.children === 'Adicionar compromisso').props.onClick(); h.render()
  assert.equal(h.find('input').find(n => n.props.name === 'data').props.min, '2026-11-14')
  await h.find('form')[0].props.onSubmit({ preventDefault() {}, currentTarget: { titulo: 'Passado', data: '2026-11-13', inicio: '09:00', fim: '10:00', tipo: 'geral' } }); h.render()
  assert.equal(h.calls.length, 0)
  assert.ok(h.find('p').some(n => n.props.role === 'alert' && /datas passadas/.test(n.props.children)))
})
test('permissões fechadas por padrão; membro não tem criação no dia', async () => {
  for (const perfil of ['membro', null]) {
    const h = tela(perfil); await h.ready(); h.abrirDia()
    assert.equal(h.find('Button').filter(n => n.props.children === 'Adicionar compromisso' && n.props.type !== 'submit').length, 0)
    assert.equal(h.find('Dialog')[0].props.open, false)
  }
})
test('projeto exige cliente, filtra opções e limpa vínculo na troca', async () => {
  const h = tela(); await h.ready(); h.abrirDia()
  h.find('Button').find(n => n.props.children === 'Adicionar compromisso').props.onClick(); h.render()
  assert.equal(h.find('select')[2].props.disabled, true)
  h.find('select')[1].props.onChange({ target: { value: '1' } }); h.render()
  assert.equal(h.find('select')[2].props.disabled, false)
  assert.deepEqual(h.find('option').filter(n => n.props.children === 'Projeto 1').map(n => n.props.value), [10])
  assert.equal(h.find('option').some(n => n.props.children === 'Projeto 2'), false)
  h.find('select')[2].props.onChange({ target: { value: '10' } }); h.render()
  h.find('select')[1].props.onChange({ target: { value: '2' } }); h.render()
  assert.equal(h.find('select')[2].props.value, '')
})
test('envio duplicado bloqueado; falha conserva formulário e permite retry', async () => {
  let reject
  const h = tela('administrador', () => new Promise((_, r) => { reject = r }))
  await h.ready(); h.abrirDia()
  h.find('Button').find(n => n.props.children === 'Adicionar compromisso').props.onClick(); h.render()
  const event = { preventDefault() {}, currentTarget: { titulo: 'Reunião', data: '2026-11-14', inicio: '09:00', fim: '10:00', tipo: 'geral' } }
  const first = h.find('form')[0].props.onSubmit(event)
  await h.find('form')[0].props.onSubmit(event)
  assert.equal(h.calls.length, 1)
  assert.equal(h.calls[0].cliente_id, null)
  reject(new Error('Falha ao salvar')); await first; h.render()
  assert.equal(h.find('Dialog')[0].props.open, true)
  assert.ok(h.find('p').some(n => n.props.role === 'alert' && n.props.children === 'Falha ao salvar'))
  assert.equal(h.find('fieldset')[0].props.disabled, false)
})
