const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const ts = require('typescript')
const vm = require('node:vm')

function harness(load) {
  let cursor = 0
  const slots = [], effects = []
  const jsx = (type, props) => ({ type, props })
  const react = {
    useState(initial) {
      const i = cursor++
      if (!(i in slots)) slots[i] = initial
      return [slots[i], (value) => { slots[i] = typeof value === 'function' ? value(slots[i]) : value }]
    },
    useEffect(fn, deps) {
      const i = cursor++, prev = slots[i]
      if (!prev || deps.some((v, j) => v !== prev.deps[j])) {
        prev?.cleanup?.()
        slots[i] = { deps }
        effects.push(() => { slots[i].cleanup = fn() })
      }
    },
  }
  const exports = {}
  const code = ts.transpileModule(fs.readFileSync(path.join(__dirname, '../app/dashboard/page.tsx'), 'utf8'), {
    compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX },
  }).outputText
  const components = new Proxy({}, { get: (_, key) => key })
  vm.runInNewContext(code, {
    exports, AbortController, Intl,
    require: (key) => key === 'react' ? react : key === 'react/jsx-runtime' ? { jsx, jsxs: jsx } : key === '@/lib/dashboard' ? {
      obterResumoPainel: load,
      prepararSerie: (x) => x,
      formatarData: (x) => x,
      formatarDecimal: (x) => x,
    } : components,
  })
  return {
    render() { cursor = 0; const tree = exports.default(); effects.splice(0).forEach((fn) => fn()); return tree },
    unmount() { slots.forEach((slot) => slot?.cleanup?.()) },
  }
}
function nodes(tree, type, result = []) {
  if (Array.isArray(tree)) tree.forEach((child) => nodes(child, type, result))
  else if (tree && typeof tree === 'object') {
    if (tree.type === type) result.push(tree)
    nodes(tree.props?.children, type, result)
  }
  return result
}
const flush = () => new Promise((resolve) => setImmediate(resolve))
const resumo = { inicio: '2026-11-01', fim: '2026-11-02', total_receitas: '33.34', total_despesas: '0.00', lucro_total: '33.34', margem_lucro: '100.00', serie_diaria: [{ data: '2026-11-01', receitas: '33.34', despesas: '0.00' }] }

test('cards carregam skeleton; faixa precede grafico; dados reais alimentam cards e tabela', async () => {
  const h = harness(async () => resumo)
  let tree = h.render()
  assert.equal(nodes(tree, 'StatCard').length, 4)
  assert.ok(nodes(tree, 'StatCard').every((card) => card.props.isLoading))
  assert.equal(nodes(tree, 'LoadingState').length, 1)
  const sections = nodes(tree, 'div')[0].props.children
  assert.equal(sections[2].type, 'nav')
  assert.equal(sections[3].type, 'ContentCard')
  await flush(); tree = h.render()
  assert.equal(nodes(tree, 'StatCard')[0].props.value, 'R$ 33.34')
  assert.equal(nodes(tree, 'Line').length, 2)
  assert.equal(nodes(tree, 'table').length, 1)
  assert.equal(nodes(tree, 'EmptyState').length, 0)
  h.unmount()
})
test('erro nao vira zero; retry limpa resumo e recupera resposta', async () => {
  let falha = true, chamadas = 0
  const h = harness(async () => { chamadas++; if (falha) throw new Error('offline'); return resumo })
  h.render(); await flush()
  let tree = h.render()
  assert.equal(nodes(tree, 'ErrorState').length, 1)
  assert.ok(nodes(tree, 'StatCard').every((card) => card.props.value === '—'))
  falha = false
  nodes(tree, 'ErrorState')[0].props.onRetry()
  h.render(); tree = h.render()
  assert.equal(nodes(tree, 'LoadingState').length, 1)
  await flush(); tree = h.render()
  assert.equal(chamadas, 2)
  assert.equal(nodes(tree, 'ErrorState').length, 0)
  assert.equal(nodes(tree, 'StatCard')[0].props.value, 'R$ 33.34')
  h.unmount()
})
test('zero real mostra vazio e margem indisponivel; desmontagem cancela requisicao', async () => {
  let signal
  const h = harness(async (s) => { signal = s; return { ...resumo, total_receitas: '0.00', lucro_total: '0.00', margem_lucro: null } })
  h.render(); await flush()
  const tree = h.render()
  assert.equal(nodes(tree, 'EmptyState').length, 1)
  assert.equal(nodes(tree, 'StatCard')[0].props.value, 'R$ 0.00')
  assert.equal(nodes(tree, 'StatCard')[3].props.value, '—')
  assert.equal(nodes(tree, 'LineChart').length, 0)
  h.unmount()
  assert.equal(signal.aborted, true)
})
