const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const vm = require('node:vm')
const ts = require('typescript')
function load(file, request) {
 const exports = {}
 vm.runInNewContext(ts.transpileModule(fs.readFileSync(require('node:path').join(__dirname, '..', file), 'utf8'), {compilerOptions:{module:ts.ModuleKind.CommonJS}}).outputText, {exports, require: key => key === './api' ? {apiRequest:request} : {}, URLSearchParams, Error, BigInt})
 return exports
}
test('cancelamento exige motivo aparado com 50 caracteres e envia PATCH', async () => {
 const calls = [], api = load('lib/projects.ts', async (...args) => {calls.push(args); return {}})
 await assert.rejects(async () => api.updateProjectStatus(1, 'cancelado', ' curto '), /50/)
 await api.updateProjectStatus(1, 'cancelado', ' ' + 'a'.repeat(50) + ' ')
 assert.deepEqual(JSON.parse(calls[0][1].body), {status:'cancelado',motivo_cancelamento:'a'.repeat(50)})
})
test('conversão envia somente nome e descrição e retorna projeto', async () => {
 const calls = [], api = load('lib/orcamentos.ts', async (...args) => {calls.push(args); return {id:8}})
 const result = await api.converterOrcamento(2, {nome:' Projeto ',descricao:' Descrição '})
 assert.equal(result.id, 8)
 assert.equal(calls[0][0], '/orcamentos/2/projeto')
 assert.deepEqual(JSON.parse(calls[0][1].body), {nome:'Projeto',descricao:'Descrição'})
 await api.converterOrcamento(2, {nome:'a'.repeat(120),descricao:null})
 await assert.rejects(api.converterOrcamento(2, {nome:'a'.repeat(121),descricao:null}), /120/)
})
test('PUT de projeto cancelado mantém motivo persistido', async () => {
 const calls = [], api = load('lib/projects.ts', async (...args) => {calls.push(args); return {}})
 await api.updateProject(1, {nome:'Nome alterado',status:'cancelado',motivo_cancelamento:'a'.repeat(50)})
 assert.equal(JSON.parse(calls[0][1].body).motivo_cancelamento, 'a'.repeat(50))
 let cursor = 0
 const slots = [], effects = [], writes = []
 const jsx = (type, props) => ({type,props})
 const project = {id:1,cliente_id:1,nome:'Cancelado',receita_prevista:'0.00',custo_previsto:'0.00',status:'cancelado',descricao:null,motivo_cancelamento:'a'.repeat(50)}
 const deps = {
  react: {useState(initial){const i=cursor++; if(!(i in slots)) slots[i]=initial; return [slots[i], value=>{slots[i]=typeof value==='function'?value(slots[i]):value}]},useEffect(fn){effects.push(fn)}},
  'react/jsx-runtime': {jsx,jsxs:jsx},
  'next/navigation': {useRouter:()=>({push(){}})},
  '@/lib/api': {ApiError:Error},
  '@/lib/clients': {listClientsCompletos:async()=>[{id:1,nome:'Cliente'}]},
  '@/lib/masks': {formatCurrency:v=>String(v),currencyToNumber:Number,maskCurrency:v=>v},
  '@/lib/projects': {getProject:async()=>project,updateProject:async(id,body)=>writes.push(body),projectStatusOptions:[]},
  './buttons': {Button:'Button'}, './form-elements':{Input:'Input',Select:'Select',Textarea:'Textarea'},
  './page-components':{FormActions:'FormActions',FormSection:'FormSection'},
  './validated-form':{ValidatedForm:props=>({type:'ValidatedForm',...props})},
  '@/components/dashboard/ui-states':{LoadingState:'LoadingState'},
 }
 const exports = {}
 vm.runInNewContext(ts.transpileModule(fs.readFileSync(require('node:path').join(__dirname,'../components/dashboard/project-form.tsx'),'utf8'),{compilerOptions:{module:ts.ModuleKind.CommonJS,jsx:ts.JsxEmit.ReactJSX}}).outputText,{exports,require:key=>deps[key],Error})
 exports.ProjectForm({projectId:1})
 effects[0]()
 await new Promise(resolve=>setImmediate(resolve))
 cursor=0
 const tree=exports.ProjectForm({projectId:1})
 tree.props.onSubmit()
 await new Promise(resolve=>setImmediate(resolve))
 assert.equal(writes[0].status,'cancelado')
 assert.equal(writes[0].motivo_cancelamento,project.motivo_cancelamento)
})
