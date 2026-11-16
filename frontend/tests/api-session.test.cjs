const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const ts = require('typescript')

function api(status, codigo, initialToken = 'current', malformedBody = false) {
  let token = initialToken, finish
  const events = [], exports = {}
  vm.runInNewContext(ts.transpileModule(fs.readFileSync('lib/api.ts', 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText, {
    exports, Headers, Event,
    localStorage: { getItem: () => token },
    window: { dispatchEvent: event => events.push(event.type) },
    fetch: () => new Promise(resolve => { finish = () => resolve({ ok: false, status, json: async () => { if (malformedBody) throw new SyntaxError('invalid JSON'); return { codigo } } }) }),
  })
  return { events, request: exports.apiRequest, finish: () => finish(), setToken: value => { token = value } }
}

test('401 with current token emits session expiry even without JSON error body', async () => {
  const h = api(401, undefined, 'current', true)
  const request = h.request('/clientes'); h.finish()
  await assert.rejects(request, error => error.status === 401)
  assert.deepEqual(h.events, ['sessao-expirada'])
})
test('late 401 from old token does not expire a new session', async () => {
  const h = api(401)
  const request = h.request('/clientes'); h.setToken('new'); h.finish()
  await assert.rejects(request)
  assert.deepEqual(h.events, [])
})
test('anonymous 401, ordinary 403 and 503 do not expire session', async () => {
  for (const [status, token] of [[401, null], [403, 'current'], [503, 'current']]) {
    const h = api(status, undefined, token)
    const request = h.request('/clientes'); h.finish(); await assert.rejects(request)
    assert.deepEqual(h.events, [])
  }
})
test('subscription denial retains existing block event', async () => {
  const h = api(403, 'ASSINATURA_BLOQUEADA')
  const request = h.request('/clientes'); h.finish(); await assert.rejects(request)
  assert.deepEqual(h.events, ['assinatura-bloqueada'])
})
