const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const ts = require('typescript')

// Exercise guard rendering and effects; blocked children must never enter its tree.
function guard(request, pathname = '/dashboard') {
  const slots = [], pending = [], listeners = {}, removed = [], redirects = []
  let cursor, dirty, tree, token = 'token'
  const react = {
    createContext: () => ({ Provider: 'Provider' }), useContext: () => null,
    useState(initial) { const i = cursor++; if (!(i in slots)) slots[i] = initial; return [slots[i], v => { const n = typeof v === 'function' ? v(slots[i]) : v; dirty ||= n !== slots[i]; slots[i] = n }] },
    useCallback(fn, deps) { const i = cursor++; if (!slots[i] || deps.some((v,j) => v !== slots[i].deps[j])) slots[i] = {deps, fn}; return slots[i].fn },
    useEffect(fn, deps) { const i = cursor++; if (!slots[i] || deps.some((v,j) => v !== slots[i].deps[j])) { slots[i]?.cleanup?.(); slots[i] = { deps }; pending.push(() => { slots[i].cleanup = fn() }) } },
  }
  const router = { replace: p => redirects.push(p) }
  class ApiError extends Error { constructor(status) { super(); this.status = status } }
  const exports = {}
  const deps = { react, 'react/jsx-runtime': { jsx: (type, props) => ({type, props}), jsxs: (type, props) => ({type, props}) }, 'next/navigation': { useRouter: () => router, usePathname: () => pathname }, '@/lib/api': { apiRequest: request, ApiError }, '@/lib/auth-types': {}, '@/components/dashboard/buttons': { Button: 'Button' }, '@/components/dashboard/ui-states': { LoadingState: 'LoadingState' } }
  vm.runInNewContext(ts.transpileModule(fs.readFileSync('components/auth/dashboard-auth-guard.tsx','utf8'), { compilerOptions: {module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX} }).outputText, { exports, require: k => deps[k] || {}, localStorage: { getItem: () => token, setItem() {}, removeItem: k => removed.push(k) }, window: {addEventListener: (k,f) => listeners[k] = f, removeEventListener: k => delete listeners[k]} })
  function render() { let loops = 0; do { dirty = false; cursor = 0; tree = exports.DashboardAuthGuard({children:'BUSINESS'}); pending.splice(0).forEach(f => f()); if (++loops > 10) throw Error('unstable effect'); } while(dirty); return tree }
  return { render, listeners, removed, redirects, ApiError, setToken(value) { token = value }, navigate(p) { pathname = p }, get tree() { return JSON.stringify(tree) } }
}
const user = active => ({ ativo:true, perfil:'proprietario', empresa:{status:'ativo'}, assinatura:{acesso_ativo:active} })
const tick = () => new Promise(r => setImmediate(r))
test('blocked subscription never mounts business children and retains token', async () => {
  const h = guard(async () => user(false)); h.render(); await tick(); h.render()
  assert.ok(!h.tree.includes('BUSINESS')); assert.ok(h.tree.includes('Assinatura')); assert.deepEqual(h.removed, [])
})
test('configuration remains available for blocked subscription', async () => {
  const h = guard(async () => user(false), '/dashboard/configuracoes'); h.render(); await tick(); h.render(); assert.ok(h.tree.includes('BUSINESS'))
})
test('active subscription renders children then focus rechecks suspension', async () => {
  let active = true
  const h = guard(async () => user(active)); h.render(); await tick(); h.render(); assert.ok(h.tree.includes('BUSINESS'))
  active = false; assert.equal(typeof h.listeners.focus, 'function'); h.listeners.focus(); h.render(); assert.ok(h.tree.includes('BUSINESS'), 'focus must preserve mounted form until context resolves'); await tick(); h.render(); assert.ok(!h.tree.includes('BUSINESS')); assert.deepEqual(h.removed, [])
})
test('navigation preserves authenticated children without fetching context again', async () => {
  let calls = 0
  const h = guard(async () => { calls++; return user(true) }); h.render(); await tick(); h.render()
  h.navigate('/dashboard/servicos'); h.render(); assert.ok(h.tree.includes('BUSINESS'))
  await tick(); h.render(); assert.equal(calls, 1)
})
test('leaving configuration still blocks business for inactive subscription', async () => {
  const h = guard(async () => user(false), '/dashboard/configuracoes'); h.render(); await tick(); h.render()
  assert.ok(h.tree.includes('BUSINESS'))
  h.navigate('/dashboard/servicos'); h.render(); assert.ok(!h.tree.includes('BUSINESS'))
})
test('session expiry event hides children and prevents in-flight validation restoring session', async () => {
  let resolve
  let request = async () => user(true)
  const h = guard(() => request()); h.render(); await tick(); h.render()
  request = () => new Promise(r => { resolve = r })
  h.listeners.focus()
  assert.equal(typeof h.listeners['sessao-expirada'], 'function')
  h.listeners['sessao-expirada'](); h.render(); assert.ok(!h.tree.includes('BUSINESS'))
  resolve(user(true)); await tick(); h.render(); assert.ok(!h.tree.includes('BUSINESS'))
  assert.deepEqual(h.removed, ['auth_token', 'auth_user']); assert.deepEqual(h.redirects, ['/login'])
})
test('subscription denial event hides business immediately while rechecking', async () => {
  let resolve
  let request = async () => user(true)
  const h = guard(() => request()); h.render(); await tick(); h.render()
  request = () => new Promise(r => { resolve = r })
  h.listeners['assinatura-bloqueada'](); h.render(); assert.ok(!h.tree.includes('BUSINESS'))
  resolve(user(false)); await tick(); h.render(); assert.ok(!h.tree.includes('BUSINESS')); assert.deepEqual(h.removed, [])
})
test('401 during focus clears session and redirects', async () => {
  let request = async () => user(true)
  const h = guard(() => request()); h.render(); await tick(); h.render()
  request = async () => { throw new h.ApiError(401) }
  h.listeners.focus(); await tick(); h.render()
  assert.deepEqual(h.removed, ['auth_token', 'auth_user']); assert.deepEqual(h.redirects, ['/login'])
})
test('old context success or 401 cannot affect a replacement token', async () => {
  for (const denied of [false, true]) {
    let finish
    const h = guard(() => new Promise((resolve, reject) => { finish = () => denied ? reject(new h.ApiError(401)) : resolve(user(true)) }))
    h.render(); h.setToken('replacement'); finish(); await tick(); h.render()
    assert.ok(!h.tree.includes('BUSINESS')); assert.deepEqual(h.removed, []); assert.deepEqual(h.redirects, [])
  }
})
test('503 keeps session and offers retry instead of login', async () => {
  const h = guard(async () => { throw new Error('503') }); h.render(); await tick(); h.render(); assert.deepEqual(h.removed, []); assert.deepEqual(h.redirects, []); assert.ok(h.tree.includes('Tentar novamente'))
})
