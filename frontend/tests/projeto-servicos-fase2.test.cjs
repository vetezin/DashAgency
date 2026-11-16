const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const vm = require('node:vm')
const ts = require('typescript')
function load(request) {
 const exports = {}
 vm.runInNewContext(ts.transpileModule(fs.readFileSync(path.join(__dirname, '../lib/projeto-servicos.ts'), 'utf8'), {compilerOptions:{module:ts.ModuleKind.CommonJS}}).outputText, {exports, require:()=>({apiRequest:request}), Error})
 return exports
}
test('serviços usam projeto e item corretos sem alterar orçamento', async () => {
 const calls = [], api = load(async (...args)=>calls.push(args))
 assert.equal(typeof api.adicionarServicoProjeto, 'function')
 await api.adicionarServicoProjeto(8, 3, '2.5')
 await api.atualizarQuantidadeProjeto(8, 12, '4')
 await api.removerServicoProjeto(8, 12)
 await api.moverServicoProjeto(8, 12, 7)
 assert.deepEqual(calls.map(c=>c[0]), ['/projetos/8/servicos','/projetos/8/servicos/12','/projetos/8/servicos/12','/projetos/8/servicos/12/coluna'])
 assert.deepEqual(JSON.parse(calls[0][1].body), {servico_id:3,quantidade:'2.5'})
 assert.deepEqual(JSON.parse(calls[3][1].body), {coluna_id:7})
})
test('quantidades inválidas não chegam à API', async () => {
 const calls = [], api = load(async (...args)=>calls.push(args))
 for (const value of ['0','-1','NaN','Infinity','1.0001','1000000000','']) {
  await assert.rejects(async()=>api.atualizarQuantidadeProjeto(1,2,value), /quantidade/i)
 }
 assert.equal(calls.length,0)
})
module.exports = { load }
