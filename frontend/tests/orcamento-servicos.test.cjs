const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const ts = require('typescript')
function load(file, dependencies = {}, document = undefined) {
  const exports = {}
  vm.runInNewContext(ts.transpileModule(fs.readFileSync(path.join(__dirname, '..', file), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText,
    { exports, require: key => dependencies[key], URLSearchParams, Error, BigInt, document })
  return exports
}
function client(request = async () => ({})) {
  const pagination = load('lib/pagination.ts')
  return load('lib/orcamentos.ts', { './api': { apiRequest: request }, './pagination': pagination,
    './servicos': load('lib/servicos.ts', { './api': { apiRequest: request }, './pagination': pagination }) })
}
const linha = { servico_id: 7, descricao: 'Consultoria', quantidade: '0.5', valor_unitario: '2.01' }
const dados = { descricao: 'Proposta comercial', data_emissao: '2026-11-12', cliente_id: 1, status: 'pendente' }
test('decimal exato HALF_UP por item e soma, sem arredondamento binário', () => {
  const api = client()
  assert.equal(typeof api.subtotalServico, 'function', 'cálculo decimal ausente')
  assert.equal(api.subtotalServico(linha), '1.01')
  assert.equal(api.totalServicos([linha, linha]), '2.02')
  assert.equal(api.subtotalServico({ ...linha, quantidade: '999999999.999', valor_unitario: '9999999999.99' }), '9999999999980000000.00')
})
test('payload composto preserva ids e ordem, permite catálogo repetido, rejeita vazio/limites', async () => {
  const calls = [], api = client(async (...args) => { calls.push(args); return {} })
  await api.criarOrcamento({ ...dados, servicos: [linha, linha] })
  const payload = JSON.parse(calls[0][1].body)
  assert.equal(payload.servicos.length, 2)
  assert.equal(payload.valor_final, '2.02')
  await api.atualizarOrcamento(1, { ...dados, servicos: [{ ...linha, id: 22 }, { ...linha, id: 11 }] })
  assert.deepEqual(JSON.parse(calls[1][1].body).servicos.map(l => l.id), [22, 11])
  await api.atualizarOrcamento(1, { ...dados, servicos: [{ ...linha, id: 11 }] })
  assert.equal(JSON.parse(calls[2][1].body).servicos.length, 1)
  for (const servicos of [[], [{ ...linha, quantidade: '0' }], [{ ...linha, quantidade: '1.0001' }], [{ ...linha, valor_unitario: '1.001' }], [{ ...linha, valor_unitario: '-1' }], [{ ...linha, descricao: 'x' }], [{ ...linha, valor_unitario: '9999999999.99', quantidade: '2' }], [{ ...linha, valor_unitario: '0' }], [{ ...linha, id: 1 }, { ...linha, id: 1 }]]) {
    await assert.rejects(api.criarOrcamento({ ...dados, servicos }))
  }
})
test('legado PUT omite composição e mantém decimal manual; POST sem itens falha', async () => {
  const calls = [], api = client(async (...args) => { calls.push(args); return {} })
  await api.atualizarOrcamento(3, { ...dados, valor_final: '12.30' })
  assert.deepEqual(JSON.parse(calls[0][1].body), { ...dados, valor_final: '12.30' })
  await assert.rejects(api.criarOrcamento({ ...dados, valor_final: '12.30' }))
  await assert.rejects(api.atualizarOrcamento(3, { ...dados, valor_final: '1.005' }))
})
test('inclusão copia nome/descrição limitada; histórico mantém valores e ids', () => {
  const api = client()
  const item = api.novoItemServico({ id: 7, nome: 'Consultoria', descricao: 'x'.repeat(300), preco_base: '15.20', ativo: true })
  assert.equal(item.descricao.length, 200)
  assert.match(item.descricao, /^Consultoria — /)
  assert.equal(item.id, undefined)
  assert.equal(item.quantidade, '1')
  assert.throws(() => api.novoItemServico({ id: 7, ativo: false }))
})
test('abertura edição exige detalhe completo e catálogo inteiro >100; falhas propagam', async () => {
  const api = client(async url => {
    if (url === '/orcamentos/3') return { ...dados, id: 3, servicos: [{ ...linha, id: 90, ordem: 0, subtotal: '1.01' }] }
    const page = Number(new URLSearchParams(url.split('?')[1]).get('page'))
    return { itens: Array.from({ length: page === 1 ? 100 : 5 }, (_, i) => ({ id: (page - 1) * 100 + i + 1, ativo: true })), page, size: 100, total_itens: 105, total_paginas: 2 }
  })
  const result = await api.carregarFormularioOrcamento(3)
  assert.equal(result.catalogo.length, 105)
  assert.equal(result.orcamento.servicos[0].id, 90)
  assert.equal(result.orcamento.servicos[0].valor_unitario, '2.01')
  await assert.rejects(client(async url => { if (url.startsWith('/orcamentos')) throw Error('detalhe falhou'); return {} }).carregarFormularioOrcamento(3), /detalhe falhou/)
  await assert.rejects(client(async url => url.startsWith('/orcamentos') ? { id: 3 } : { itens: [], page: 1, size: 100, total_itens: 0, total_paginas: 0 }).carregarFormularioOrcamento(3), /composição/)
  await assert.rejects(client(async () => { throw Error('catálogo falhou') }).carregarFormularioOrcamento(), /catálogo falhou/)
})

// ---------------------------------------------------------------------------
// Nível de página: tela de orçamentos com React/JSX simulados.
// ---------------------------------------------------------------------------
function texto(no) {
  if (no === null || no === undefined || no === false || no === true) return ''
  if (typeof no === 'string' || typeof no === 'number') return String(no)
  if (Array.isArray(no)) return no.map(texto).join('')
  return texto(no.props?.children)
}
function tela(perfil = 'proprietario', opcoes = {}) {
  const {
    orcamentos = [],
    detalhe = null,
    catalogo = [{ id: 1, nome: 'Consultoria', descricao: 'Analise', preco_base: '5.00', ativo: true }],
    falharDetalhe = false,
    falharCatalogo = false,
    aguardarCatalogo = Promise.resolve(),
  } = opcoes
  const requisicoes = []
  let cursor = 0
  let cursorPagina = 0
  const slots = [], effects = [], listeners = {}
  const document = { activeElement: null, body: {}, addEventListener: (chave, fn) => { listeners[chave] = fn }, removeEventListener: chave => { delete listeners[chave] } }
  const nodes = new Map()
  function node(chave) {
    if (!nodes.has(chave)) nodes.set(chave, { focus() { document.activeElement = this }, contains(alvo) { return alvo === this }, querySelectorAll: () => [], querySelector: () => null })
    return nodes.get(chave)
  }
  const react = {
    useState(inicial) {
      const i = cursor++
      if (!(i in slots)) slots[i] = typeof inicial === 'function' ? inicial() : inicial
      return [slots[i], valor => { slots[i] = typeof valor === 'function' ? valor(slots[i]) : valor }]
    },
    useRef(inicial) { const i = cursor++; if (!(i in slots)) slots[i] = { current: inicial }; return slots[i] },
    useMemo(fn, deps) {
      const i = cursor++
      const anterior = slots[i]
      if (!anterior || deps.length !== anterior.deps.length || deps.some((valor, j) => valor !== anterior.deps[j])) slots[i] = { deps, valor: fn() }
      return slots[i].valor
    },
    useLayoutEffect(fn, deps) {
      const i = cursor++
      const anterior = slots[i]
      if (!anterior || deps.length !== anterior.deps.length || deps.some((valor, j) => valor !== anterior.deps[j])) {
        anterior?.cleanup?.()
        slots[i] = { deps, cleanup: null }
        effects.push(() => { slots[i].cleanup = fn() })
      }
    },
    createContext: () => ({ Provider: ({ children }) => children }),
    useContext: () => ({}),
  }
  const jsx = (type, props) => ({ type, props })
  const apiRequest = async (url, init = {}) => {
    requisicoes.push({ url, method: init.method ?? 'GET', body: init.body })
    if (url.startsWith('/servicos?')) {
      await aguardarCatalogo
      if (falharCatalogo) throw new Error('catalogo indisponivel')
      return { itens: catalogo, page: 1, size: 100, total_itens: catalogo.length, total_paginas: 1 }
    }
    if (url.startsWith('/orcamentos/')) {
      if (falharDetalhe) throw new Error('detalhe indisponivel')
      return detalhe
    }
    if (url.startsWith('/orcamentos?')) return { itens: orcamentos, page: 1, size: 20, total_itens: orcamentos.length, total_paginas: 1 }
    if (url === '/orcamentos') return { id: 99 }
    return {}
  }
  const pagination = load('lib/pagination.ts')
  const servicosModulo = load('lib/servicos.ts', { './api': { apiRequest }, './pagination': pagination })
  const orcamentosModulo = load('lib/orcamentos.ts', { './api': { apiRequest }, './pagination': pagination, './servicos': servicosModulo })
  const deps = {
    react,
    'next/navigation': { useRouter: () => ({ push() {} }) },
    '@/lib/clients': { listClientsCompletos: async () => [{id:1,nome:'Cliente'}] },
    'react/jsx-runtime': { jsx, jsxs: jsx },
    'lucide-react': { Pencil: 'Pencil', Power: 'Power', PowerOff: 'PowerOff', Trash2: 'Trash2', ArrowUp: 'ArrowUp', ArrowDown: 'ArrowDown', Plus: 'Plus' },
    '@/components/auth/dashboard-auth-guard': { useUsuarioAtual: () => ({ perfil, empresa: { id: 1, nome: 'Agencia', status: 'ativo' } }) },
    '@/components/dashboard/use-lista-paginada': {
      useBuscaDigitada: valor => valor,
      useListaPaginada: () => ({
        resultado: { itens: orcamentos, size: 20, total_itens: orcamentos.length, total_paginas: 1 },
        pagina: 1, setPagina() {}, isLoading: false, feedback: null, setFeedback() {}, recarregar: async () => {},
      }),
    },
    '@/lib/api': { ApiError: class ApiError extends Error {} },
    '@/lib/dates': { formatDateBr: valor => valor, dataLocalHoje: () => '2026-11-15' },
    '@/lib/masks': load('lib/masks.ts'),
    '@/lib/servicos': servicosModulo,
    '@/lib/orcamentos': orcamentosModulo,
  }
  for (const [arquivo, nomes] of Object.entries({ cards: ['ContentCard'], layout: ['DashboardLayout'], buttons: ['Button'], 'data-table': ['DataTable', 'StatusBadge'], filters: ['FilterBar'], 'form-elements': ['Input', 'Select', 'Textarea'], modal: ['Modal', 'ConfirmModal'], 'ui-states': ['LoadingState'] })) {
    deps[`@/components/dashboard/${arquivo}`] = Object.fromEntries(nomes.map(nome => [nome, nome]))
  }
  deps['@/lib/form-validation'] = load('lib/form-validation.ts')
  deps['@/components/dashboard/validated-form'] = load('components/dashboard/validated-form.tsx', deps, document)
  deps['@/components/dashboard/orcamento-servicos-form'] = load('components/dashboard/orcamento-servicos-form.tsx', deps, document)
  const Page = load('app/dashboard/orcamentos/page.tsx', deps, document).default

  let arvore = null
  function coletar(no, saida = []) {
    if (!no || typeof no !== 'object') return saida
    if (typeof no.type === 'function') { coletar(no.type(no.props), saida); return saida }
    saida.push(no)
    for (const filho of [no.props?.children].flat(Infinity)) coletar(filho, saida)
    return saida
  }
  function render() {
    cursor = 0
    arvore = Page()
    cursorPagina = cursor
    cursor = cursorPagina
    for (const elemento of coletar(arvore)) {
      const ref = elemento.props?.ref
      if (!ref) continue
      const chave = elemento.props.id ?? elemento.props['aria-labelledby'] ?? elemento.props['aria-label'] ?? 'background'
      const alvo = node(chave)
      if (typeof ref === 'function') ref(alvo); else ref.current = alvo
    }
    effects.splice(0).forEach(efeito => efeito())
  }
  function find(tipo) {
    cursor = cursorPagina
    return coletar(arvore).filter(no => no.type === tipo)
  }
  function botao(rotulo) { return find('Button').find(no => no.props['aria-label'] === rotulo) }
  function aviso() {
    const alertas = find('p').filter(no => no.props.role === 'alert' && no.props.className?.includes('text-destructive'))
    return alertas[alertas.length - 1]
  }
  render()
  return { render, find, botao, aviso, requisicoes, document, node, listeners }
}
const orcamentoBase = { id: 3, empresa_id: 1, descricao: 'Proposta comercial', cliente_id: 1, projeto_id: null, valor_sugerido: '15.00', valor_final: '15.00', status: 'pendente', data_emissao: '2026-11-12', criado_em: null, atualizado_em: null }
const linhaBase = { id: 90, servico_id: 1, descricao: 'Consultoria', quantidade: '2', valor_unitario: '5.00', ordem: 0, subtotal: '10.00' }

test('membro não recebe cadastro, edição, status ou exclusão', () => {
  const h = tela('membro', { orcamentos: [orcamentoBase] })
  assert.equal(h.find('ContentCard')[0].props.action, undefined)
  const acoes = h.find('DataTable')[0].props.columns.find(coluna => coluna.key === 'actions').render(orcamentoBase)
  assert.doesNotMatch(texto(acoes), /Excluir|Aprovar|Editar/)
  assert.equal(typeof h.find('DataTable')[0].props.onRowClick, 'function')
  assert.equal(h.find('Modal').length, 2)
  assert.equal(h.find('ConfirmModal').length, 0)
})
test('aprovado abre somente leitura e oferece conversão sem editar ou excluir', async () => {
  const aprovado = { ...orcamentoBase, status: 'aprovado' }
  const h = tela('proprietario', { orcamentos: [aprovado], detalhe: { ...aprovado, servicos: [linhaBase] } })
  const acoes = h.find('DataTable')[0].props.columns.find(coluna => coluna.key === 'actions').render(aprovado)
  assert.match(texto(acoes), /Gerar projeto/)
  assert.doesNotMatch(texto(acoes), /Excluir|Editar|Aprovar/)
  h.find('DataTable')[0].props.onRowClick(aprovado)
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  assert.equal(h.find('Input').find(no => no.props.id === 'orcamento-descricao').props.disabled, true)
  await h.find('form')[0].props.onSubmit({preventDefault(){}})
  assert.equal(h.requisicoes.filter(r => r.method === 'PUT').length, 0)
})
test('membro pode converter aprovado e convertido mostra Ver projeto', () => {
  const h = tela('membro')
  const render = h.find('DataTable')[0].props.columns.find(coluna => coluna.key === 'actions').render
  assert.match(texto(render({...orcamentoBase,status:'aprovado'})), /Gerar projeto/)
  const convertido = texto(render({...orcamentoBase,status:'aprovado',projeto_id:8}))
  assert.match(convertido, /Ver projeto/)
  assert.doesNotMatch(convertido, /Converter em projeto|Excluir/)
})
test('falha no detalhe ou no catálogo impede abrir formulário incompleto', async () => {
  const comFalhaDeDetalhe = tela('proprietario', { orcamentos: [orcamentoBase], falharDetalhe: true })
  comFalhaDeDetalhe.find('DataTable')[0].props.onRowClick(orcamentoBase)
  await new Promise(resolve => setImmediate(resolve))
  comFalhaDeDetalhe.render()
  assert.equal(comFalhaDeDetalhe.find('Modal')[0].props.isOpen, false, 'formulário não abre com detalhe falho')
  assert.match(texto(comFalhaDeDetalhe.find('div').find(no => no.props.role === 'alert')), /detalhe indisponivel/)
  const comFalhaDeCatalogo = tela('proprietario', { falharCatalogo: true })
  comFalhaDeCatalogo.find('ContentCard')[0].props.action.onClick()
  await new Promise(resolve => setImmediate(resolve))
  comFalhaDeCatalogo.render()
  assert.equal(comFalhaDeCatalogo.find('Modal')[0].props.isOpen, false, 'formulário não abre sem catálogo completo')
  assert.match(texto(comFalhaDeCatalogo.find('div').find(no => no.props.role === 'alert')), /catalogo indisponivel/)
})
test('serviço inativo do histórico permanece visível e não é oferecimento novo', async () => {
  const h = tela('proprietario', {
    orcamentos: [orcamentoBase],
    detalhe: { ...orcamentoBase, servicos: [{ ...linhaBase, id: 77, servico_id: 99 }] },
  })
  h.find('DataTable')[0].props.onRowClick(orcamentoBase)
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  assert.match(texto(h.find('table')[0]), /Servi.* #99 \(inativo\)/, 'servico inativo continua na linha')
  const seletorCatalogo = h.find('Select').find(no => no.props.id === 'orcamento-servico-novo')
  assert.ok(seletorCatalogo.props.options.every(opcao => opcao.value !== '99'), 'inativo nao e oferecido para novas linhas')
})
test('novo orçamento exige serviço e bloqueia envio duplicado', async () => {
  const h = tela('proprietario')
  h.find('ContentCard')[0].props.action.onClick()
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  h.find('Input').find(no => no.props.id === 'orcamento-descricao').props.onChange({ target: { value: 'Proposta comercial' } })
  h.find('Input').find(no => no.props.id === 'orcamento-emissao').props.onChange({ target: { value: '2026-11-12' } })
  h.find('Select').find(no => no.props.id === 'orcamento-cliente').props.onChange({ target: {value:'1'} })
  h.render()
  await h.find('form')[0].props.onSubmit({ preventDefault() {} })
  h.render()
  assert.equal(h.requisicoes.filter(requisicao => requisicao.method === 'POST').length, 0, 'sem serviço não envia')
  assert.match(texto(h.aviso()), /Acrescente pelo menos um serviço/)
  h.find('Select').find(no => no.props.id === 'orcamento-servico-novo').props.onChange({ target: { value: '1' } })
  h.render()
  h.find('Button').find(no => no.props.children === 'Adicionar serviço').props.onClick()
  h.render()
  const evento = { preventDefault() {} }
  const primeira = h.find('form')[0].props.onSubmit(evento)
  await h.find('form')[0].props.onSubmit(evento)
  assert.equal(h.requisicoes.filter(requisicao => requisicao.method === 'POST').length, 1, 'envio duplicado bloqueado')
  await primeira
  const corpo = JSON.parse(h.requisicoes.find(requisicao => requisicao.method === 'POST').body)
  assert.equal(corpo.servicos.length, 1)
  assert.equal(corpo.servicos[0].servico_id, 1)
  assert.equal(corpo.valor_final, '5.00')
})

test('dataLocalHoje usa a data local do navegador', () => {
  const dates = load('lib/dates.ts')
  assert.equal(dates.dataLocalHoje(new Date(2026, 0, 1, 23, 30)), '2026-01-01')
})

test('aprovação pendente usa revisão e confirmação antes de uma chamada aprovar', async () => {
  const h = tela('proprietario', { orcamentos: [orcamentoBase], detalhe: { ...orcamentoBase, servicos: [linhaBase] } })
  const acoes = h.find('DataTable')[0].props.columns.find(coluna => coluna.key === 'actions').render(orcamentoBase)
  const aprovar = acoes.props.children.find(botao => texto(botao).includes('Aprovar'))
  aprovar.props.onClick({ stopPropagation() {} })
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  const modalRevisao = h.find('Modal').find(no => no.props.title === 'Revisar orçamento')
  assert.ok(modalRevisao, 'revisão abre primeiro')
  assert.equal(modalRevisao.props.isOpen, true)
  assert.equal(h.find('ConfirmModal').filter(no => no.props.isOpen).length, 0, 'confirmação ainda não aberta')
  const confirmar = h.find('Button').find(no => texto(no).includes('Confirmar'))
  confirmar.props.onClick()
  h.render()
  const confirmacao = h.find('ConfirmModal').find(no => no.props.isOpen)
  assert.ok(confirmacao, 'confirmação aberta')
  assert.equal(confirmacao.props.title, 'Aprovar orçamento')
  assert.match(confirmacao.props.message, /Após a aprovação, este orçamento não poderá mais ser editado/)
  assert.equal(confirmacao.props.confirmLabel, 'Aprovar e criar projeto')
  confirmacao.props.onConfirm()
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  const chamadas = h.requisicoes.filter(requisicao => requisicao.method === 'POST' && requisicao.url === '/orcamentos/3/aprovar')
  assert.equal(chamadas.length, 1, 'apenas uma chamada de aprovação')
  assert.deepEqual(JSON.parse(chamadas[0].body), { nome: 'Proposta comercial', descricao: 'Proposta comercial', valor_final: '15.00' })
  const status = h.find('div').find(no => no.props.role === 'status')
  assert.match(texto(status), /Orçamento aprovado e projeto criado\./)
})

test('reprovado não oferece Aprovar e aprovado histórico usa conversão sem renegociar valor', async () => {
  const reprovado = { ...orcamentoBase, status: 'reprovado' }
  const hReprovado = tela('proprietario', { orcamentos: [reprovado] })
  const acoesReprovado = hReprovado.find('DataTable')[0].props.columns.find(coluna => coluna.key === 'actions').render(reprovado)
  assert.doesNotMatch(texto(acoesReprovado), /Aprovar/)

  const aprovado = { ...orcamentoBase, status: 'aprovado' }
  const h = tela('membro', { orcamentos: [aprovado], detalhe: { ...aprovado, servicos: [linhaBase] } })
  const acoes = h.find('DataTable')[0].props.columns.find(coluna => coluna.key === 'actions').render(aprovado)
  const gerar = acoes.props.children.find(botao => texto(botao).includes('Gerar projeto'))
  gerar.props.onClick({ stopPropagation() {} })
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  assert.equal(h.find('Input').some(no => no.props.id === 'revisao-valor-final'), false, 'histórico não renegocia valor final')
  h.find('Button').find(no => texto(no).includes('Confirmar')).props.onClick()
  h.render()
  h.find('ConfirmModal').find(no => no.props.isOpen).props.onConfirm()
  await new Promise(resolve => setImmediate(resolve))
  h.render()
  const chamadas = h.requisicoes.filter(requisicao => requisicao.method === 'POST' && requisicao.url === '/orcamentos/3/projeto')
  assert.equal(chamadas.length, 1)
  assert.deepEqual(JSON.parse(chamadas[0].body), { nome: 'Proposta comercial', descricao: 'Proposta comercial' })
})
