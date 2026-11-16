const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const ts = require('typescript')
const vm = require('node:vm')
const React = require('react')
const { renderToStaticMarkup } = require('react-dom/server')
function load(file) {
 const exports = {}
 const code = ts.transpileModule(fs.readFileSync(path.join(__dirname, '..', file), 'utf8'), { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText
 vm.runInNewContext(code, { exports, require: (name) => name === '@/components/ui/skeleton' ? { Skeleton: (props) => React.createElement('div', { ...props, 'data-slot': 'skeleton' }) } : name === './buttons' ? { Button: (props) => React.createElement('button', props) } : require(name) })
 return exports
}
test('espera de leitura tem skeleton acessivel em vez de spinner', () => {
 const { LoadingState } = load('components/dashboard/ui-states.tsx')
 const html = renderToStaticMarkup(React.createElement(LoadingState, { message: 'Carregando clientes...' }))
 assert.match(html, /data-slot="skeleton"/)
 assert.match(html, /role="status"/)
 assert.match(html, /Carregando clientes/)
 assert.doesNotMatch(html, /animate-spin/)
})
test('card oculta total anterior enquanto consulta carrega', () => {
 const { StatCard } = load('components/dashboard/cards.tsx')
 const html = renderToStaticMarkup(React.createElement(StatCard, { title: 'Total', value: '999,99', isLoading: true }))
 assert.match(html, /data-slot="skeleton"/)
 assert.doesNotMatch(html, /999,99/)
})
test('card reserva texto auxiliar durante carregamento sem revelar total anterior', () => {
 const { StatCard } = load('components/dashboard/cards.tsx')
 const html = renderToStaticMarkup(React.createElement(StatCard, { title: 'Total', value: '999,99', isLoading: true, change: { value: 'Acumulado por vencimento', type: 'neutral' } }))
 assert.match(html, /Acumulado por vencimento/)
 assert.doesNotMatch(html, /999,99/)
})
test('combo pendente mostra skeleton sem opcoes antigas e outros filtros continuam', () => {
 const { FilterBar } = load('components/dashboard/filters.tsx')
 const html = renderToStaticMarkup(React.createElement(FilterBar, { searchValue: '', onSearchChange() {}, filters: [
  { label: 'Projeto', value: '', isLoading: true, options: [{ value: '1', label: 'Projeto antigo' }], onChange() {} },
  { label: 'Status', value: 'todos', options: [{ value: 'todos', label: 'Todos' }], onChange() {} },
 ] }))
 assert.match(html, /Carregando Projeto/)
 assert.match(html, /data-slot="skeleton"/)
 assert.doesNotMatch(html, /Projeto antigo/)
 assert.match(html, /aria-label="Status"/)
})
test('modal abre em 200ms sem blur e respeita movimento reduzido', () => {
 const { Modal } = load('components/dashboard/modal.tsx')
 const html = renderToStaticMarkup(React.createElement(Modal, { isOpen: true, onClose() {}, title: 'Editar' }, 'Conteudo'))
 assert.match(html, /duration-200/)
 assert.match(html, /zoom-in-\[98%\]/)
 assert.match(html, /motion-reduce:animate-none/)
 assert.doesNotMatch(html, /backdrop-blur|transition-all|duration-150/)
})
