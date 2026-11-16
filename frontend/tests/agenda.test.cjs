const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const ts = require('typescript')
const vm = require('node:vm')
function carregar(arquivo, apiRequest = async () => ({})) {
  const exports = {}
  const code = ts.transpileModule(fs.readFileSync(path.join(__dirname, '../lib', arquivo), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText
  vm.runInNewContext(code, { exports, require: () => ({ apiRequest }), URLSearchParams, Date })
  return exports
}
test('agenda usa intervalo inclusivo, array e caminhos sem /api duplicado', async () => {
  const chamadas = []
  const api = carregar('agenda.ts', async (...args) => { chamadas.push(args); return [] })
  const signal = new AbortController().signal
  assert.equal((await api.listarCompromissos('2026-11-01', '2026-11-30', signal)).length, 0)
  assert.equal(chamadas[0][0], '/agenda/compromissos?data_inicio=2026-11-01&data_fim=2026-11-30')
  assert.equal(chamadas[0][1].signal, signal)
  const payload = { titulo: 'Teste', data: '2026-11-14', hora_inicio: null, hora_fim: null, dia_inteiro: true, cliente_id: null, projeto_id: null, tipo: 'interno', observacoes: null }
  await api.criarCompromisso(payload)
  await api.atualizarCompromisso(7, payload)
  await api.excluirCompromisso(7)
  assert.equal(chamadas[1][1].method, 'POST')
  assert.deepEqual(JSON.parse(chamadas[1][1].body), payload)
  assert.equal(chamadas[2][0], '/agenda/compromissos/7')
  assert.equal(chamadas[2][1].method, 'PUT')
  assert.equal(chamadas[3][1].method, 'DELETE')
  assert.deepEqual(Object.keys(api.tiposCompromisso).sort(), ['atendimento', 'entrega', 'geral', 'interno', 'producao', 'reuniao'])
})
test('datas locais preservam calendário exato e fevereiro bissexto', () => {
  const api = carregar('agenda-datas.ts')
  const dias = api.diasCalendario(new Date(2024, 1, 1))
  assert.equal(dias.length, 29)
  assert.equal(api.chaveData(dias[0]), '2024-02-01')
  assert.equal(api.chaveData(dias[28]), '2024-02-29')
})
