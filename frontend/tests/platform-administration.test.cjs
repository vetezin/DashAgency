const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const ts = require('typescript')
function load(file, deps = {}, extra = {}) {
 const exports = {}
 vm.runInNewContext(ts.transpileModule(fs.readFileSync(path.join(__dirname, '..', file), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText, { exports, require: k => deps[k], URLSearchParams, Date, Error, ...extra })
 return exports
}
function client(request) { return load('lib/platform-administration.ts', { './api': { apiRequest: request }, './pagination': load('lib/pagination.ts'), './auth-types': load('lib/auth-types.ts') }) }
function componente(storage, extra = {}) {
  const vazio = () => null
  return load('components/dashboard/platform-administration.tsx', {
    'react': { useState: () => [undefined, () => {}], useEffect: () => {}, useRef: () => ({ current: null }), useCallback: (fn) => fn },
    'react/jsx-runtime': { jsx: vazio, jsxs: vazio, Fragment: 'Fragment' },
    'next/navigation': { useRouter: () => ({ replace() {} }) },
    '@/components/dashboard/cards': { ContentCard: vazio },
    '@/components/dashboard/buttons': { Button: vazio },
    '@/components/dashboard/form-elements': { Input: vazio, Select: vazio },
    './platform-audit': { PlatformAudit: vazio },
    './platform-companies': { PlatformCompanies: vazio },
    './platform-subscriptions': { PlatformSubscriptions: vazio },
    '@/lib/api': load('lib/api.ts'),
    '@/lib/auth-types': load('lib/auth-types.ts'),
    '@/lib/pagination': load('lib/pagination.ts'),
    '@/lib/platform-administration': client(async () => ({})),
  }, { localStorage: storage, ...extra })
}
test('listas administrativas: rotas e filtros reais, página 1-based', async () => {
 const calls = []; const api = client(async p => { calls.push(p); return { itens: [], total_paginas: 0 } })
 await api.listarEmpresas({ busca: ' Acme ', status_empresa: 'ativo', status_assinatura: 'suspenso' }, 2, 100)
 await api.listarAssinaturas({ empresa_id: 7, status: 'pendente' })
 await api.listarAuditoria({ empresa_id: 7, ator_usuario_id: 2, acao: 'ativar', inicio: '2026-01-01T00:00:00Z' })
 assert.match(calls[0], /^\/administracao\/empresas\?/)
 const q = new URLSearchParams(calls[0].split('?')[1]); assert.equal(q.get('page'), '2'); assert.equal(q.get('size'), '100'); assert.equal(q.get('busca'), 'Acme'); assert.equal(q.get('status_assinatura'), 'suspenso')
 assert.match(calls[1], /\/assinaturas\?empresa_id=7&status=pendente&page=1&size=20/)
 assert.match(calls[2], /\/auditoria\?/); assert.match(calls[2], /ator_usuario_id=2/)
 await assert.rejects(async () => api.listarEmpresas({}, 0)); await assert.rejects(async () => api.listarEmpresas({}, 1, 101))
})
test('comandos: motivo, versão e validade explícita; suspensão não inventa prazo', async () => {
 const calls = []; const api = client(async (p, o) => { calls.push([p, JSON.parse(o.body)]) })
 for (const fn of ['ativarAssinatura', 'reativarAssinatura', 'alterarValidadeAssinatura']) {
  await api[fn](4, { motivo: ' Revisão ', versao: 2, expira_em: '2099-01-01T00:00:00-03:00' })
  for (const expira_em of [null, undefined, '', '2099-01-01T00:00:00', '2020-01-01T00:00:00Z']) await assert.rejects(async () => api[fn](4, { motivo: 'x', versao: 2, expira_em }))
 }
 await api.suspenderAssinatura(4, { motivo: 'Pausa', versao: 3, expira_em: null })
 assert.deepEqual(calls.map(c => c[0]), ['/administracao/assinaturas/4/ativar', '/administracao/assinaturas/4/reativar', '/administracao/assinaturas/4/validade', '/administracao/assinaturas/4/suspender'])
 assert.deepEqual(calls[0][1], { motivo: 'Revisão', versao: 2, expira_em: '2099-01-01T00:00:00-03:00' }); assert.deepEqual(calls[3][1], { motivo: 'Pausa', versao: 3 })
 await assert.rejects(async () => api.suspenderAssinatura(4, { motivo: ' ', versao: 0 }))
})
test('ApiError preserva código opcional e compatibilidade', async () => {
 const { ApiError, apiRequest } = load('lib/api.ts', {}, { localStorage: { getItem: () => 'token' }, Headers, fetch: async () => ({ ok: false, status: 403, json: async () => ({ detalhe: 'Negado', codigo: 'ASSINATURA_BLOQUEADA' }) }) })
 assert.equal(new ApiError('x', 409).codigo, undefined)
 await assert.rejects(apiRequest('/x'), e => e.status === 403 && e.codigo === 'ASSINATURA_BLOQUEADA')
})
test('seção global: ausente para perfis comuns, presente só com contexto válido, escondida após 403 de privilégio', () => {
  const api = client(async () => ({}))
  const semConcessao = { perfil: 'proprietario', ativo: true, permissoes_plataforma: [] }
  const superadmin = { id: 1, perfil: 'proprietario', ativo: true, permissoes_plataforma: ['superadmin'] }
  for (const perfil of ['proprietario', 'administrador', 'membro']) {
    assert.equal(api.podeVerAdministracao({ usuario: { perfil, ativo: true, permissoes_plataforma: [] }, carregando: false, negado: false }), false)
  }
  assert.equal(api.podeVerAdministracao({ usuario: semConcessao, carregando: false, negado: false }), false)
  assert.equal(api.podeVerAdministracao({ usuario: superadmin, carregando: false, negado: false }), true)
  assert.equal(api.podeVerAdministracao({ usuario: superadmin, carregando: true, negado: false }), false, 'sem contexto carregado a seção não aparece')
  assert.equal(api.podeVerAdministracao({ usuario: superadmin, carregando: false, negado: true }), false, '403 de privilégio esconde a seção')
  assert.equal(api.podeVerAdministracao({ usuario: null, carregando: false, negado: false }), false)
})
test('decisão de erro: 401 encerra sessão, 403 revoga privilégio, 403 de assinatura e 409 mantêm token', () => {
  const api = client(async () => ({}))
  assert.equal(api.decisaoErro({ status: 401 }), 'encerrar_sessao')
  assert.equal(api.decisaoErro({ status: 403 }), 'revogar_permissao')
  assert.equal(api.decisaoErro({ status: 403, codigo: 'PERMISSAO_PLATAFORMA_NEGADA' }), 'revogar_permissao')
  assert.equal(api.decisaoErro({ status: 403, codigo: 'ASSINATURA_BLOQUEADA' }), 'manter_sessao')
  assert.equal(api.decisaoErro({ status: 409 }), 'manter_sessao')
  assert.equal(api.classificarErro({ status: 403, codigo: 'ASSINATURA_BLOQUEADA' }), 'assinatura')
  assert.match(api.mensagemErro({ status: 403, codigo: 'ASSINATURA_BLOQUEADA' }), /assinatura/i)
})
test('transições espelham o backend: comandos por status e exigência de validade', () => {
  const api = client(async () => ({}))
  assert.deepEqual([...api.acoesDisponiveis('pendente')], ['ativar', 'validade'])
  assert.deepEqual([...api.acoesDisponiveis('ativo')], ['suspender', 'validade'])
  assert.deepEqual([...api.acoesDisponiveis('suspenso')], ['reativar', 'validade'])
  assert.deepEqual([...api.acoesDisponiveis('expirado')], ['reativar', 'validade'])
  assert.deepEqual([...api.acoesDisponiveis('cancelado')], [])
  assert.deepEqual([...api.acoesDisponiveis('avaliacao')], [])
  assert.equal(api.exigeValidade('suspender'), false)
  for (const acao of ['ativar', 'reativar', 'validade']) assert.equal(api.exigeValidade(acao), true)
  assert.match(api.descricaoEfeito('validade', 'expirado', false), /continua bloqueada/)
  assert.match(api.descricaoEfeito('validade', 'ativo', true), /O acesso exige empresa ativa, inicio ausente ou ja alcancado/)
})
test('nenhum instante viaja sem fuso explícito', () => {
  const api = client(async () => ({}))
  assert.equal(api.comporInstante('2099-01-01T00:00', '-03:00'), '2099-01-01T00:00:00-03:00')
  assert.match(api.comporInstante('2099-01-01T00:00', '+00:00'), /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\+00:00$/)
  assert.match(api.deslocamentoLocal(), /^[+-]\d{2}:\d{2}$/)
  assert.equal(api.comporInstante('2099-01-01T00:00', '00:00'), '2099-01-01T00:00:00+00:00')
  assert.equal(api.formatarInstante('2099-01-01T03:00:00Z'), '01/01/2099, 03:00 (UTC)')
})
test('401 limpa a sessão e redireciona para o login', () => {
  const removidos = []
  const destinos = []
  const storage = { removeItem: (chave) => removidos.push(chave), getItem: () => 'token' }
  const mod = componente(storage)
  mod.encerrarSessao({ replace: (url) => destinos.push(url) })
  assert.deepEqual(removidos, ['auth_token', 'auth_user'])
  assert.deepEqual(destinos, ['/login'])
})
test('capacidade global: perfil não concede; contexto inválido não concede', () => {
 const auth = load('lib/auth-types.ts')
 for (const perfil of ['proprietario', 'administrador', 'membro']) assert.equal(auth.temPermissaoPlataforma({ perfil, ativo: true, permissoes_plataforma: [] }), false)
 assert.equal(auth.temPermissaoPlataforma(null), false)
 assert.equal(auth.temPermissaoPlataforma({ ativo: false, permissoes_plataforma: ['superadmin'] }), false)
 assert.equal(auth.temPermissaoPlataforma({ id: 1, ativo: true, permissoes_plataforma: ['superadmin'] }), true)
})
