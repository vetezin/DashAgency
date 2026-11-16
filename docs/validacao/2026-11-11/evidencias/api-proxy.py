from pathlib import Path
import csv,json
P=Path(__file__).resolve().parent
exec((P/'api-auditoria.py').read_text(encoding='utf-8').split('try: main()')[0])
events=json.loads((OUT/'api-resultados.json').read_text(encoding='utf-8'))
fixtures=json.loads((OUT/'api-fixtures.json').read_text(encoding='utf-8'))
with (OUT.parent/'matriz-api.csv').open(encoding='utf-8-sig') as f:rows=list(csv.DictReader(f))
for i in [400,401,402]:
    events[i]['resultado']='NAO_APLICAVEL';events[i]['nota']='URL incorreta do teste. Frontend usa /backend-api/api; /api nao tem rewrite. 404 esperado para rota nao implementada.'
    rows[i]['resultado']='NAO_APLICAVEL';rows[i]['observado']='404; teste apontava fora do contrato de proxy'
status,auth=call('POST','/api/auth/login',dict(identifier=fixtures['main']['username'],password=PASSWORD),who=None)
assert status==200
tokens['main']=auth['access_token'];BASE='http://127.0.0.1:3000'
for path in ['/backend-api/api/health','/backend-api/api/auth/me','/backend-api/api/revenues']:
    test('proxy contrato correto','proxy','GET',path)
BASE='http://127.0.0.1:8000'
# Cobertura alias de exclusao PT: somente grupo descartavel novo.
for mod,typ in [('receitas','revenue'),('despesas','expense')]:
    data=dict(project_id=fixtures['projeto'],category_id=fixtures['categorias'][typ],total_amount='1.00',due_date='2026-11-11',description='API DESCARTAVEL alias PT')
    group=test('grupo simples descartavel alias PT',mod,'POST','/api/'+mod,data,201)
    test('excluir grupo alias PT',mod,'DELETE','/api/'+mod+'/grupos/'+group[0]['installment_group_id'],expected=204)
    test('grupo alias PT releitura',mod,'GET','/api/'+mod+'/'+str(group[0]['id']),expected=404)
# Revalidar dados de negocio de todas escritas finais sem exigir nanos identicos.
for mod in ['clientes','projetos','categorias','receitas','despesas']:
    expected=fixtures['final_'+mod]
    clean=lambda x:[{k:v for k,v in o.items() if not k.endswith('_at')} for o in x]
    test('releitura final negocio exato',mod,'GET','/api/'+mod,check=lambda x:clean(x)==clean(expected))
(OUT/'api-resultados.json').write_text(json.dumps(events,ensure_ascii=False,indent=2),encoding='utf-8')
with (OUT.parent/'matriz-api.csv').open('w',newline='',encoding='utf-8-sig') as f:
    w=csv.DictWriter(f,fieldnames=['caso','modulo','metodo_rota','entrada','esperado','observado','resultado','evidencia']);w.writeheader();w.writerows(rows)
from collections import Counter
print(dict(Counter(e['resultado'] for e in events)))
print('Fixture resumo:',{k:len(v) if isinstance(v,list) else v for k,v in fixtures.items() if k.startswith('final_')})
print('Parcial:',{k:len(v) if isinstance(v,list) else v for k,v in fixtures.get('execucao_parcial',{}).items() if k!='user'})
