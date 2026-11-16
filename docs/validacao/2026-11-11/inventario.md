# Inventario de Rotas e Endpoints - Auditorria Funcional 2026-11-11

## Objetivo

Inventariar todas as rotas, endpoints, açoes, perfis e classificação de disponibilidade encontrados durante a auditoria de seguranca e funcionalidade.

## Rotas Publicas (sem autenticacao)

| Caminho | Metodo | Tags | Acao | Status |
|---------|--------|------|------|--------|
| / | GET | saudacao | obter inicio | 200 |
| /api/health | GET | saudacao | verificar saúde | 200 |
| /api/saude | GET | saudacao | verificar saude | 200 |
| /docs, /swagger-ui/**, /openapi.json** | GET | documentacao | acessar API docs | 200 |
| /api/autenticacao/entrar | POST | autenticacao | login | 200 |
| /api/autenticacao/cadastrar-empresa | POST | autenticacao | cadastro empresa | 201 |

## Rotas Protegidas (requerem Bearer JWT)

| Caminho | Metodo | Tags | Acao | Perfil minim | Isolamento |
|---------|--------|------|------|-------------|------------|
| /api/auth/me | GET | autenticacao | obter usuario atual | owner/admin | por company_id |
| /api/companies/me | GET | empresa | buscar empresa | owner | company_id obrigatorio |
| /api/empresas/atual | GET/PUT | empresa | atualizar dados | owner | company_id propio |
| /api/clients | GET/POST | cliente | listar/criar cliente | owner | company_id próprio |
| /api/clients/{id} | GET/PUT/DELETE | cliente | ler/atualizar/excluir cliente | owner | company_id próprio |
| /api/projects | GET/POST | projeto | listar/criar projeto | owner | company_id próprio |
| /api/projects/{id} | GET/PUT/PATCH/DELETE | projeto | operacoes projeto | owner | company_id próprio |
| /api/categories | GET/POST | categoria | listar/criar categoria | owner | company_id próprio |
| /api/categories/{id} | GET/PUT/PATCH/DELETE | categoria | operacoes categoria | owner | company_id próprio |
| /api/revenues | GET/POST | receita | listar/criar receita | owner | company_id próprio |
| /api/revenues/{id} | GET/PUT/PATCH/DELETE | receita | operacoes receita | owner | company_id próprio |
| /api/expenses | GET/POST | despesa | listar/criar despesa | owner | company_id próprio |
| /api/expenses/{id} | GET/PUT/PATCH/DELETE | despesa | operacoes despesa | owner | company_id próprio |
| /api/dashboard/overview | GET | painel | resumo do painel | owner | company_id próprio |
| /api/painel/resumo | GET | painel | resumo do painel | owner | company_id próprio |
| /api/autenticacao/usuario-atual | GET | autenticacao | usuario atual (DTO) | owner | company_id próprio |

## Rotas com seguranca de empresa (company_id obrigatorio em relacionamentos)

- Todos os controllers validam company_id via conversor JWT (ConversorAutenticacaoUsuario)
- Projeto -> Cliente -> Empresa: validaçao em cadeia (projeta.belongsTo.cliente.belongsTo.empresa)
- Receita/Despesa -> Projeto -> Cliente -> Empresa: mesma cadeia de validacao
- Categoria operacoes validam empresa via assinatura ativa

## Perfis de usuario suportados

| Perfil | Valor Externo | Permissoes |
|--------|--------------|------------|
| PROPRIETARIO | owner | Pode desativar empresa, gerenciar todos os recursos, aprovar assinatura |
| ADMINISTRADOR | admin | Pode gerenciar recursos da empresa, sem direito a desativar |
| MEMBRO | member | Acesso restrito (nao visível nas rotas testadas, configurado no enum) |

## Disponibilidade por modulo

| Modulo | Listar | Criar | Buscar | Atualizar | Excluir | Alterar Status |
|--------|--------|-------|--------|-----------|---------|----------------|
| Clientes | PASS | PASS | PASS | 404/422 ( estrangeira ) | 404 ( estrangeira ) | 404 ( estrangeira ) |
| Projetos | PASS | PASS | PASS | 404/422 ( estrangeira ) | 404 ( estrangeira ) | 404 ( estrangeira ) |
| Categorias | PASS | PASS | PASS | 404/422 ( estrangeira ) | 404 ( estrangeira ) | 404 ( estrangeira ) |
| Receitas | PASS | PASS | PASS | PASS | 204 (grupo) | PASS |
| Despesas | PASS | PASS | PASS | PASS | 204 (grupo) | PASS |

## Fixtures de teste criadas

| ID | Modulo | Acao | Dados | Empresa |
|----|--------|------|-------|---------|
| cliente-a | cliente | criar | nome: Audit Seg Cliente a | company_id 7 |
| cliente-b | cliente | criar | nome: Audit Seg Cliente b | company_id 8 |
| project-a | projetos | criar | nome: Audit Seg Projeto a, client_id: cliente-a | company_id 7 |
| project-b | projetos | criar | nome: Audit Seg Projeto b, client_id: cliente-b | company_id 8 |
| revenue-category-a | categorias | criar | tipo: revenue, ativo: true | company_id 7 |
| revenue-category-b | categorias | criar | tipo: revenue, ativo: true | company_id 8 |
| expense-category-a | categorias | criar | tipo: expense, ativo: true | company_id 7 |
| expense-category-b | categorias | criar | tipo: expense, ativo: true | company_id 8 |
| revenue-a | receitas | criar | projeto-a, category-revenue-a, amount: 10 | company_id 7 |
| revenue-b | receitas | criar | project-b, category-revenue-b, amount: 10 | company_id 8 |
| expense-a | despesas | criar | project-a, category-expense-a, amount: 10 | company_id 7 |
| expense-b | despesas | criar | project-b, category-expense-b, amount: 10 | company_id 8 |

## Observacoes de inventario

- Endpoints de seguranca (/auth/*) permitem cadastro e login sem autenticacao (permitAll)
- Todos os outros endpoints exigem token JWT valido com company_id valido
- Relacionamentos estrangeiros (outra empresa) sao rejeitados em operacoes de escrita/atualizacao
- Listagens filtram automaticamente por company_id do usuario autenticado
- Painel/dashboard exibe dados sinteticos (valores demonstrativos) quando nao ha lancamentos
- Swagger/OpenAPI expoes seguranca esquema "autenticacaoBearer" em todos os controllers protegidos