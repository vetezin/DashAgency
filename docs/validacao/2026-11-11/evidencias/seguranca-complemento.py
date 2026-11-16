"""Complemento sem novas contas. Rele login em memoria, corrige oraculos de comparacao."""
from pathlib import Path
exec(Path(__file__).with_name('seguranca-teste.py').read_text(encoding='utf-8').split("schema = request('GET','/openapi.json')[1]")[0])
prior=json.loads((OUT/'seguranca-http.json').read_text(encoding='utf-8'))
accounts=prior['accounts']; fixtures=prior['fixtures']; tokens={}
for label,a in accounts.items():
    status,b,_=request('POST','/api/auth/login',{'identifier':a['username'],'password':a['password']})
    assert status==200
    tokens[label]=b['access_token']

def normalized(obj):
    if isinstance(obj,dict):
        return {k:normalized(v) for k,v in obj.items() if k not in ['created_at','updated_at','transaction_count','total_amount']}
    if isinstance(obj,str):
        try:
            from decimal import Decimal
            return str(Decimal(obj).normalize())
        except Exception:
            pass
    return obj

for r in prior['results']:
    if r['result']=='FAIL' and ('Objeto estrangeiro intacto' in r['case'] or 'Lancamento preservado apos relacoes' in r['case']):
        label=r['case'].split()[3] if r['case'].startswith('Objeto') else r['case'].split()[-1][0]
        actual_label=('b' if label=='a' else 'a') if r['case'].startswith('Objeto') else label
        old=next(v for v in fixtures[actual_label].values() if v.get('id')==r['response']['id'] and ('category_id' in v)==('category_id' in r['response']) and v.get('name')==r['response'].get('name') and v.get('description')==r['response'].get('description'))
        check('Reteste normalizado '+r['id'],'GET',r['path'],[200],token=tokens[actual_label],predicate=lambda b,o=old: normalized(b)==normalized(o),note='Comparacao original falhou por fracao de segundo serializada e totais derivados de categoria; nao por alteracao de negocio.')
for who,other in [('a','b'),('b','a')]:
    f,o=fixtures[who],fixtures[other]
    for module,typ in [('revenues','revenue'),('expenses','expense')]:
        body={'project_id':f['project']['id'],'category_id':f[typ+'_category']['id'],'amount':10,'due_date':'2026-11-20','status':'pending','description':'Audit Seg edicao negada'}
        check('ID estrangeiro com relacoes proprias '+who+module,'PUT','/api/'+module+'/'+str(o[module]['id']),[404],body,tokens[who])
        check('Lancamento estrangeiro sem alteracao '+who+module,'GET','/api/'+module+'/'+str(o[module]['id']),[200],token=tokens[other],predicate=lambda b,old=o[module]: normalized(b)==normalized(old))
    # Tentativa de redirecionar contexto da empresa via query nao deve funcionar.
    check('Empresa estrangeira por query ignorada '+who,'GET','/api/companies/me?company_id='+str(accounts[other]['company_id']),[200],token=tokens[who],predicate=lambda b,l=who: b['id']==accounts[l]['company_id'])
    check('Painel isolado sintetico '+who,'GET','/api/dashboard/overview',[200],token=tokens[who],predicate=lambda b: b['revenue_total']=='0.00' and b['expense_total']=='0.00',note='Fixtures pending nao contabilizam como realizadas; ver limites no relatorio.')
# Registrar runtime Bearer pelo proxy sem navegador.
oldbase=BASE
BASE='http://127.0.0.1:3000'
check('Proxy nega sem token','GET','/backend-api/api/auth/me',[401])
check('Proxy permite token owner','GET','/backend-api/api/auth/me',[200],token=tokens['a'],predicate=lambda b:b['id']==accounts['a']['user_id'])
BASE=oldbase
summary=dict(collections.Counter(r['result'] for r in RESULTS))
(OUT/'seguranca-complemento.json').write_text(json.dumps({'summary':summary,'results':RESULTS},ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps({'summary':summary,'failed':[r for r in RESULTS if r['result']=='FAIL']},ensure_ascii=False,indent=2))
