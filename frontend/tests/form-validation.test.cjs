const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const ts = require('typescript')
const vm = require('node:vm')
function load() {
  const exports = {}
  const code = ts.transpileModule(fs.readFileSync('lib/form-validation.ts', 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText
  vm.runInNewContext(code, { exports })
  return exports
}
function field(value, extra = {}) { return { value, required: true, disabled: false, type: 'text', validity: { valid: true }, ...extra } }
test('obrigatoriedade rejeita vazio/espaços, mas ignora campo desabilitado', () => {
  const { fieldError } = load()
  assert.equal(fieldError(field('')), 'Campo obrigatório')
  assert.equal(fieldError(field('  ')), 'Campo obrigatório')
  assert.equal(fieldError(field('', { disabled: true })), '')
  assert.equal(fieldError(field('0')), '')
})
test('valores incorretos mantêm mensagem específica', () => {
  const { fieldError } = load()
  assert.equal(fieldError(field('x', { validity: { typeMismatch: true }, type: 'email' })), 'Informe um e-mail válido')
  assert.equal(fieldError(field('abc', { minLength: 8 })), 'Use pelo menos 8 caracteres')
  assert.equal(fieldError(field('ok')), '')
})
test('primeiro inválido recebe foco e fica visível, na ordem do formulário', () => {
  const { focusFirstInvalid } = load()
  const actions = []
  const first = { focus: () => actions.push('focus'), scrollIntoView: () => actions.push('scroll') }
  focusFirstInvalid({ querySelector: () => first })
  assert.deepEqual(actions, ['focus', 'scroll'])
  focusFirstInvalid({ querySelector: () => null })
})
