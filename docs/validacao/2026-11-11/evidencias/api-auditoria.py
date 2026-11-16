"""Auditoria local autorizada. Somente fixtures audit.api.*, sem segredos reais.
Executar uma vez; tokens ficam apenas na memoria. Nao faz SQL nem altera produto.
"""
import csv,json,urllib.request,urllib.error,uuid
from pathlib import Path
from decimal import Decimal
OUT=Path(__file__).resolve().parent
BASE='http://127.0.0.1:8000'
PASSWORD='AuditApi!2026Sintetica'
RUN='1111c'
rows=[]; events=[]; tokens={}; fixtures={}

def scrub(x):
    if isinstance(x,dict): return {k:('[REDACTED]' if k in ('access_token','password') else scrub(v)) for k,v in x.items()}
    if isinstance(x,list): return [scrub(v) for v in x]
    return x

def call(method,path,data=None,who='main',raw=False):
    headers={'Content-Type':'application/json'}
    if who in tokens: headers['Authorization']='Bearer '+tokens[who]
    body=data.encode() if raw else (json.dumps(data).encode() if data is not None else None)
    req=urllib.request.Request(BASE+path,data=body,headers=headers,method=method)
    try:
        with urllib.request.urlopen(req,timeout=20) as r: status=r.status; text=r.read().decode()
    except urllib.error.HTTPError as e: status=e.code; text=e.read().decode()
    try: obj=json.loads(text) if text else None
    except ValueError: obj=text
    return status,obj

def test(case,module,method,path,data=None,expected=200,check=None,who='main',raw=False):
    status,obj=call(method,path,data,who,raw)
    codes=expected if isinstance(expected,tuple) else (expected,)
    ok=status in codes and (check(obj) if check and status in codes else True)
    n=len(events)+1
    events.append(dict(id=n,caso=case,modulo=module,method=method,path=path,request=scrub(data),expected=list(codes),status=status,response=scrub(obj),resultado='APROVADO' if ok else 'FALHOU'))
    rows.append(dict(caso=f'API-{n:03d} {case}',modulo=module,metodo_rota=method+' '+path,entrada=json.dumps(scrub(data),ensure_ascii=False),esperado=str(codes),observado=str(status)+('; predicado atendido' if ok and check else ''),resultado='APROVADO' if ok else 'FALHOU',evidencia=f'evidencias/api-resultados.json evento {n}'))
    return obj

def reread(path,expected_obj,case='releitura sem alteracao',who='main'):
    return test(case,path,'GET',path,expected=200,check=lambda x:x==expected_obj,who=who)

def reject(case,module,method,path,data,expected,readpath=None,who='main',raw=False):
    before=call('GET',readpath,who=who)[1] if readpath else None
    test(case,module,method,path,data,expected,who=who,raw=raw)
    if readpath:reread(readpath,before,case+' / rollback',who)

def account(key,alias=False):
    u='audit.api.'+RUN+('.off' if key=='off' else '.other' if key=='other' else '')
    d=dict(company_name='Auditoria API '+key+' '+RUN,user_name='Responsavel API '+key,username=u,email=u+'@example.invalid',password=PASSWORD)
    p='/api/auth/register-company' if alias else '/api/autenticacao/cadastrar-empresa'
    reg=test('cadastro dedicado',key,'POST',p,d,201)
    auth=test('login dedicado',key,'POST','/api/auth/login',dict(identifier=u,password=PASSWORD),200)
    if not isinstance(auth,dict) or 'access_token' not in auth: raise RuntimeError('Conta sem acesso; interrompida antes de mutacoes de negocio')
    tokens[key]=auth['access_token'];fixtures[key]=dict(username=u,email=d['email'],cadastro=reg,user=auth['user'])
    return d

def main():
    for p in ['/','/api/saude','/api/health'] :test('saude', 'runtime','GET',p,who=None)
    registration=account('main'); account('other',True)
    reject('cadastro duplicado','auth','POST','/api/auth/register-company',registration,409,'/api/auth/me')
    reject('cadastro obrigatorios','auth','POST','/api/autenticacao/cadastrar-empresa',{},422,'/api/auth/me')
    for p in ['/api/auth/me','/api/autenticacao/usuario-atual']:test('usuario plano assinatura','auth','GET',p)
    test('login email legado','auth','POST','/api/autenticacao/entrar',dict(email=registration['email'],password=PASSWORD),200)
    test('senha errada','auth','POST','/api/auth/login',dict(identifier=registration['username'],password='SenhaSinteticaErrada'),401)
    company=dict(name='Auditoria API Demonstracao',cnpj='11222333000181',email='audit.api.company@example.invalid',phone='(11) 99876-5432',address='Rua Sintetica 111, Laboratorio',website='example.invalid',timezone='America/Sao_Paulo')
    test('empresa inicial','empresa','GET','/api/empresas/atual')
    saved=test('empresa atualizar','empresa','PUT','/api/companies/me',company)
    reread('/api/empresas/atual',saved,'empresa alias persistido')
    for field,value in [('name',''),('cnpj','123'),('email','invalido'),('phone','12'),('address','x'),('website','invalido'),('timezone','UTC')]:
        reject('empresa invalido '+field,'empresa','PUT','/api/empresas/atual',dict(company,**{field:value}),422,'/api/empresas/atual')
    reject('empresa cnpj duplicado','empresa','PUT','/api/empresas/atual',company,409,'/api/empresas/atual',who='other')
    c=dict(name='  Cliente API Demonstracao  ',company_name='Empresa Sintetica API',document='529.982.247-25',email='CLIENTE.API@EXAMPLE.INVALID',phone='(11) 99876-5432',address='Rua API',notes='Fixture persistida',is_active=True)
    cl=test('cliente criar','clientes','POST','/api/clientes',c,201); cid=cl['id'];fixtures['cliente']=cid
    reread('/api/clients/'+str(cid),cl)
    reject('cliente duplicado','clientes','POST','/api/clients',c,409,'/api/clientes')
    cats={}
    for typ in ['revenue','expense']:
        d=dict(name='Categoria API '+typ,type=typ,is_active=True)
        cat=test('categoria criar '+typ,'categorias','POST','/api/categorias',d,201);cats[typ]=cat['id']
        reread('/api/categories/'+str(cat['id']),cat)
        reject('categoria duplicada '+typ,'categorias','POST','/api/categories',d,409,'/api/categorias')
    fixtures['categorias']=cats
    p=dict(client_id=cid,name='Projeto API Demonstracao',expected_revenue='1000.50',expected_cost='400.20',status='planned',description='Fixture persistida')
    pr=test('projeto criar','projetos','POST','/api/projetos',p,201);pid=pr['id'];fixtures['projeto']=pid
    reread('/api/projects/'+str(pid),pr)
    reject('projeto duplicado','projetos','POST','/api/projects',p,409,'/api/projetos')
    # Outra empresa, relacionamentos estranhos sem tocar contas de outras frentes.
    other_c=test('cliente outra empresa','clientes','POST','/api/clients',c,201,who='other')
    reject('projeto cliente estrangeiro','projetos','POST','/api/projetos',dict(p,name='Nao deve existir',client_id=other_c['id']),422,'/api/projetos')
    # CRUD atualizacao e status dos tres cadastros.
    for module,alias,ident,body,patch in [('clientes','clients',cid,dict(c,name='Cliente API Demonstracao Atualizado'),{'is_active':False}),('projetos','projects',pid,dict(p,name='Projeto API Demonstracao Atualizado',status='active'),{'status':'paused'}),('categorias','categories',cats['revenue'],dict(name='Categoria API revenue Atualizada',type='revenue',is_active=True),{'is_active':False})]:
        path='/api/'+module+'/'+str(ident); saved=test('atualizar',module,'PUT','/api/'+alias+'/'+str(ident),body)
        reread(path,saved)
        saved=test('alterar status',module,'PATCH',path+'/status',patch);reread(path,saved)
        restore={'status':'active'} if module=='projetos' else {'is_active':True}
        saved=test('restaurar status',module,'PATCH','/api/'+alias+'/'+str(ident)+'/status',restore);reread(path,saved)
        reject('status null',module,'PATCH',path+'/status', {next(iter(patch)):None},422,path)
        reject('update obrigatorios',module,'PUT',path,{},422,path)
        test('buscar ausente',module,'GET','/api/'+module+'/999999999',expected=404)
        reject('update ausente',module,'PUT','/api/'+module+'/999999999',body,404,'/api/'+module)
        reject('status ausente',module,'PATCH','/api/'+module+'/999999999/status',restore,404,'/api/'+module)
        reject('delete ausente',module,'DELETE','/api/'+module+'/999999999',None,404,'/api/'+module)
    # Campos obrigatorios, null, limites e precisao.
    invalids={'clientes':(c,[('name',''),('name','x'*121),('company_name',''),('document','123'),('email','x'),('phone','1'),('is_active',None)]),'projetos':(p,[('client_id',999999999),('name',''),('name','x'*121),('expected_revenue','-0.01'),('expected_cost','1.001'),('status','INVALID'),('status',None)]),'categorias':(dict(name='Categoria valida',type='revenue'),[('name',''),('name','x'*81),('type','INVALID'),('type',None),('is_active',None)])}
    for mod,(valid,values) in invalids.items():
        reject('create obrigatorios',mod,'POST','/api/'+mod,{},422,'/api/'+mod)
        for field,value in values:reject('create invalido '+field+'='+str(value),mod,'POST','/api/'+mod,dict(valid,**{field:value}),422,'/api/'+mod)
    # Financeiros parcelados, datas fim do mes e divisao com resto.
    for mod,alias,typ,settled in [('receitas','revenues','revenue','received'),('despesas','expenses','expense','paid')]:
        base='/api/'+mod;catid=cats[typ]
        f=dict(project_id=pid,category_id=catid,total_amount='100.01',due_date='2028-01-31',installment_count=3,status='pending',description='API Demonstracao parcelada '+mod)
        group=test('criar 3 parcelas soma exata',mod,'POST',base,f,201,check=lambda x:len(x)==3 and sum(Decimal(str(v['amount'])) for v in x)==Decimal('100.01') and [v['due_date'] for v in x]==['2028-01-31','2028-02-29','2028-03-31'])
        fixtures[mod]=group
        ident=group[0]['id'];path=base+'/'+str(ident)
        for item in group:reread('/api/'+alias+'/'+str(item['id']),item)
        up=dict(project_id=pid,category_id=catid,amount='33.34',due_date='2028-02-29',status=settled,description='API parcela editada '+mod)
        saved=test('editar parcela',mod,'PUT',path,up);reread(path,saved)
        for status in ['cancelled','pending',settled]:
            saved=test('transicao '+status,mod,'PATCH','/api/'+alias+'/'+str(ident)+'/status',{'status':status});reread(path,saved)
        reject('editar moeda invalida',mod,'PUT',path,dict(up,amount='1.001'),422,path)
        reject('editar obrigatorios',mod,'PUT',path,{},422,path)
        reject('status invalido',mod,'PATCH',path+'/status',{'status':'INVALID'},422,path)
        reject('status null',mod,'PATCH',path+'/status',{'status':None},422,path)
        test('buscar ausente',mod,'GET',base+'/999999999',expected=404)
        reject('update ausente',mod,'PUT',base+'/999999999',up,404,base)
        reject('status ausente',mod,'PATCH',base+'/999999999/status',{'status':'pending'},404,base)
        reject('grupo ausente',mod,'DELETE',base+'/groups/00000000-0000-0000-0000-000000000001',None,404,base)
        reject('uuid invalido',mod,'DELETE',base+'/grupos/invalido',None,400,base)
        reject('create obrigatorios',mod,'POST',base,{},422,base)
        for field,value in [('total_amount','0'),('total_amount','-1'),('total_amount','1.001'),('total_amount','10000000000.00'),('total_amount','abc'),('due_date','2026-02-30'),('due_date',None),('installment_count',0),('installment_count',61),('installment_count',None),('status','INVALID'),('description',' '),('description','x'*256),('project_id',999999999),('category_id',999999999),('category_id',cats['expense' if typ=='revenue' else 'revenue'])]:
            reject('create invalido '+field+'='+str(value),mod,'POST',base,dict(f,**{field:value}),422,base)
        reject('JSON malformado',mod,'POST',base,'{"total_amount":',400,base,raw=True)
        # Inativacao categoria bloqueia novos lancamentos; restaurar demonstracao.
        test('desativar categoria',mod,'PATCH','/api/categorias/'+str(catid)+'/status',{'is_active':False})
        reject('categoria inativa',mod,'POST',base,f,422,base)
        test('reativar categoria',mod,'PATCH','/api/categorias/'+str(catid)+'/status',{'is_active':True})
        # Filtros PT/EN e status; teste negativo busca nao existente.
        for route in [base,'/api/'+alias]:
            test('filtro relacoes',mod,'GET',route+'?project_id='+str(pid)+'&category_id='+str(catid)+'&search=API',check=lambda x:len(x)==3 and all(v['project_id']==pid and v['category_id']==catid for v in x))
            test('filtro relacoes PT',mod,'GET',route+'?projeto_id='+str(pid)+'&categoria_id='+str(catid)+'&busca=API',check=lambda x:len(x)==3)
            test('filtro status',mod,'GET',route+'?status='+settled,check=lambda x:len(x)==1 and x[0]['status']==settled)
            test('busca vazia',mod,'GET',route+'?search=NAOEXISTE_API',check=lambda x:x==[])
        test('status filtro invalido',mod,'GET',base+'?status=INVALID',expected=422)
        test('busca excede limite',mod,'GET',base+'?busca='+'x'*121,expected=422)
        # Grupo exclusivo descartavel: duplicidade financeira permitida, sem contrato de unicidade.
        disposable=test('grupo descartavel',mod,'POST','/api/'+alias,dict(f,total_amount='0.03',installment_count=3,description='API DESCARTAVEL'),201)
        gid=disposable[0]['installment_group_id']
        test('excluir grupo descartavel',mod,'DELETE','/api/'+alias+'/groups/'+gid,expected=204)
        for item in disposable:test('grupo excluido releitura',mod,'GET',base+'/'+str(item['id']),expected=404)
        reject('excluir grupo repetido',mod,'DELETE',base+'/grupos/'+gid,None,404,base)
    # Integridade dos registros demonstrativos vinculados.
    for mod,ident in [('clientes',cid),('projetos',pid),('categorias',cats['revenue']),('categorias',cats['expense'])]:
        reject('delete vinculado bloqueado',mod,'DELETE','/api/'+mod+'/'+str(ident),None,409,'/api/'+mod+'/'+str(ident))
    reject('categoria trocar tipo vinculada','categorias','PUT','/api/categorias/'+str(cats['revenue']),dict(name='Nao deve mudar',type='expense',is_active=True),409,'/api/categorias/'+str(cats['revenue']))
    # Filtros dos cadastros e aliases; sem paginacao implementada.
    for mod,alias in [('clientes','clients'),('projetos','projects'),('categorias','categories')]:
        for route in ['/api/'+mod,'/api/'+alias]:
            test('listagem alias',mod,'GET',route)
            test('busca PT',mod,'GET',route+'?busca=API',check=lambda x:len(x)>0)
            test('busca EN',mod,'GET',route+'?search=NAOEXISTE_API',check=lambda x:x==[])
            test('filtro status valido',mod,'GET',route+'?status='+('active' if mod!='categorias' else 'inactive'),check=lambda x:all(v.get('is_active',True)==(mod!='categorias') for v in x) if mod!='projetos' else all(v['status']=='active' for v in x))
        test('filtro invalido',mod,'GET','/api/'+mod+'?status=INVALID',expected=422)
        test('busca longa',mod,'GET','/api/'+mod+'?busca='+'x'*(81 if mod=='categorias' else 121),expected=422)
    for q in ['tipo=revenue','type=expense']:
        test('filtro tipo categorias','categorias','GET','/api/categories?'+q,check=lambda x:all(v['type']==q.split('=')[1] for v in x))
    # DELETE individual sem vinculos, apenas fixture explicitamente descartavel.
    dc=test('cliente descartavel','clientes','POST','/api/clients',dict(c,name='API DESCARTAVEL',document='11144477735',email='api.descartavel@example.invalid'),201)
    dp=test('projeto descartavel','projetos','POST','/api/projects',dict(p,client_id=dc['id'],name='API DESCARTAVEL',expected_revenue=0,expected_cost=0),201)
    dk=test('categoria descartavel','categorias','POST','/api/categories',dict(name='API DESCARTAVEL',type='expense'),201)
    for mod,alias,item in [('projetos','projects',dp),('clientes','clients',dc),('categorias','categories',dk)]:
        test('excluir descartavel',mod,'DELETE','/api/'+alias+'/'+str(item['id']),expected=204)
        test('excluido releitura',mod,'GET','/api/'+mod+'/'+str(item['id']),expected=404)
    for route in ['/api/painel/resumo','/api/dashboard/overview']:test('painel demonstrativo','painel','GET',route)
    # Empresa descartavel separada. Demonstracao principal permanece ativa.
    off=account('off',True)
    reject('empresa update obrigatorios','empresa','PUT','/api/companies/me',{},422,'/api/companies/me',who='off')
    test('desativar empresa descartavel','empresa','DELETE','/api/companies/me',expected=204,who='off')
    test('empresa desativada acesso negado','empresa','GET','/api/empresas/atual',expected=(401,403),who='off')
    test('empresa desativada login negado','empresa','POST','/api/auth/login',dict(identifier=off['username'],password=PASSWORD),expected=(401,403),who=None)

try: main()
finally:
    OUT.mkdir(parents=True,exist_ok=True)
    (OUT/'api-resultados.json').write_text(json.dumps(events,ensure_ascii=False,indent=2),encoding='utf-8')
    (OUT/'api-fixtures.json').write_text(json.dumps(fixtures,ensure_ascii=False,indent=2),encoding='utf-8')
    with (OUT.parent/'matriz-api.csv').open('w',newline='',encoding='utf-8-sig') as f:
        w=csv.DictWriter(f,fieldnames=['caso','modulo','metodo_rota','entrada','esperado','observado','resultado','evidencia']);w.writeheader();w.writerows(rows)
    print(json.dumps({'total':len(rows),'aprovados':sum(x['resultado']=='APROVADO' for x in rows),'falhas':[dict(id=e['id'],caso=e['caso'],status=e['status'],response=e['response']) for e in events if e['resultado']=='FALHOU']},ensure_ascii=False,indent=2))
