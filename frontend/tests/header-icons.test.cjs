const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const ts = require('typescript')
const vm = require('node:vm')

const exportsSidebar = {}
const jsx = (type, props) => ({ type, props })
const code = ts.transpileModule(fs.readFileSync('components/dashboard/sidebar.tsx', 'utf8'), {
  compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX },
}).outputText
vm.runInNewContext(code, { exports: exportsSidebar, require: name => ({
  react: {}, 'react/jsx-runtime': { jsx, jsxs: jsx },
  'lucide-react': { CalendarDays: 'CalendarDays', Palette: 'Palette' },
  './preferencias-tema': {}, 'next/link': {}, 'next/navigation': {},
})[name] })

test('todas as seções e páginas internas recebem ícone correspondente ao menu', () => {
  assert.equal(typeof exportsSidebar.obterIconePagina, 'function')
  const rotas = ['clientes', 'projetos', 'agenda', 'orcamentos', 'servicos', 'receitas', 'despesas', 'categorias', 'relatorios', 'configuracoes']
  assert.ok(exportsSidebar.obterIconePagina('/dashboard'))
  for (const rota of rotas) {
    const principal = exportsSidebar.obterIconePagina(`/dashboard/${rota}`)
    assert.ok(principal, rota)
    assert.deepEqual(exportsSidebar.obterIconePagina(`/dashboard/${rota}/novo`), principal)
    assert.deepEqual(exportsSidebar.obterIconePagina(`/dashboard/${rota}/123/editar`), principal)
  }
  assert.equal(exportsSidebar.obterIconePagina('/dashboard/guia-estilo').type, 'Palette')
  assert.equal(exportsSidebar.obterIconePagina('/dashboard/agenda').type, 'CalendarDays')
  assert.equal(exportsSidebar.obterIconePagina('/dashboard/clientes-inexistente'), null)
})
