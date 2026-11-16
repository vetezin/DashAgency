const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const ts = require('typescript')
const vm = require('node:vm')
function carregar(apiRequest = async () => ({})) {
  const exports = {}
  const code = ts.transpileModule(fs.readFileSync(path.join(__dirname, '../lib/dashboard.ts'), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText
  vm.runInNewContext(code, { exports, require: () => ({ apiRequest }), Number, Error })
  return exports
}
test('formata decimais grandes e negativos sem perda de centavos', () => {
  const { formatarDecimal } = carregar()
  assert.equal(formatarDecimal('9007199254740993.17'), '9.007.199.254.740.993,17')
  assert.equal(formatarDecimal('-20.01'), '-20,01')
  assert.equal(formatarDecimal('0'), '0,00')
  assert.equal(formatarDecimal('33.3'), '33,30')
  assert.throws(() => formatarDecimal('NaN'))
})
test('serie usa acumulados do backend sem somar novamente e preserva originais', () => {
  const { prepararSerie } = carregar()
  const pontos = [{ data: '2026-11-01', receitas: '33.34', despesas: '0.00' }, { data: '2026-11-02', receitas: '33.34', despesas: '20.01' }]
  const serie = prepararSerie(pontos)
  assert.equal(serie[1].receitasCoordenada, 33.34)
  assert.equal(serie[1].receitas, '33.34')
  assert.equal(serie[1].despesas, '20.01')
  assert.equal(pontos[0].receitasCoordenada, undefined)
})
test('consulta endpoint agregado com cancelamento e propaga erro em vez de zero', async () => {
  const signal = new AbortController().signal
  const chamadas = []
  const api = carregar(async (...args) => { chamadas.push(args); throw new Error('indisponivel') })
  await assert.rejects(api.obterResumoPainel(signal), /indisponivel/)
  assert.equal(chamadas[0][0], '/painel/resumo')
  assert.equal(chamadas[0][1].signal, signal)
})
