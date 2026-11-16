# Baseline Docker — contratos e carregamento

## Método
Playwright em http://localhost:3000, viewport 1440x900, conta sintética de auditoria. Uma abertura completa (`page.goto`) por tela, com sessão existente. Captura de respostas /backend-api/, tamanho do corpo e request.timing().responseEnd. Observação encerrou após networkidle + 400ms. Tempos da janela (1108–1278ms) incluem esperas artificiais do teste e NÃO são tempo de renderização nem prova de lentidão. Amostra única, base pequena; não representa carga ou percentis de produção.

## Resultado antes de mudar contratos/paginação
Todas respostas abaixo: HTTP 200. Cada tela consulta /auth/me (354 bytes, 15–23ms) e /usuario/preferencias (21 bytes, 12–22ms).

- Dashboard: somente essas duas chamadas na janela observada.
- Clientes: /clients?status=all, 391 bytes, 13ms. Total 3 chamadas.
- Projetos: /projects?status=all, 400 bytes, 15ms. Total 3 chamadas.
- Receitas: /projects?status=all (400 bytes/13ms), /revenues?status=all (1106 bytes/14ms), /categories?type=revenue&status=all (234 bytes/29ms). Total 5 chamadas.
- Despesas: /expenses?status=all (493 bytes/18ms), /categories?type=expense&status=all (234 bytes/17ms), /projects?status=all (400 bytes/19ms). Total 5 chamadas.
- Categorias: /categories?type=all&status=all, 467 bytes, 15ms. Total 3 chamadas.
- Orçamentos: /auth/me adicional (354 bytes/19ms) e /orcamentos?status=all (2 bytes/11ms, lista vazia). Total 4 chamadas. Duplicação da sessão observada, causa ainda não investigada.
- Configurações: /companies/me, 365 bytes, 18ms. Total 3 chamadas.

## Inventário externo observado
- Sessão: id, name, username, email, is_active, role, company, subscription. Estruturas aninhadas ainda precisam de inventário.
- Clientes: id, company_id, name, company_name, document, email, phone, address, notes, is_active, created_at, updated_at.
- Projetos: id, company_id, client_id, client_name, client_company_name, name, expected_revenue, expected_cost, status, description, created_at, updated_at.
- Receitas: id, company_id, client_id, client_name, project_id, project_name, category_id, category_name, amount, total_amount, due_date, status, description, installment_group_id, installment_number, installment_count, created_at, updated_at, orcamento_id.
- Despesas: id, company_id, project_id, project_name, category_id, category_name, amount, total_amount, due_date, status, description, installment_group_id, installment_number, installment_count, created_at, updated_at.
- Categorias: id, company_id, name, type, is_active, transaction_count, total_amount, created_at, updated_at.
- Empresa: id, created_at, updated_at, name, status, cnpj, email, phone, address, website, timezone.
- Preferência: modo_escuro (já português).
- Orçamentos: lista vazia impede inferir campos pela amostra; examinar DTO ativo.

## Navegação interna antes das mudanças
Playwright clicando links da lateral com cache normal e aguardando resposta de listagem: início da consulta após clique em Projetos 305ms, Receitas 287ms, Despesas 301ms, Clientes 310ms. Amostra única; atraso de 250ms do código é compatível com esses tempos, mas não explica todo carregamento. Em navegação interna não foi observada nova consulta de sessão nessas quatro telas. Uma resposta de categoria da tela anterior terminou após iniciar próxima medição (tempo -20ms), desconsiderada na comparação.

## Conclusões limitadas
Na amostra pequena, APIs responderam em 11–29ms; não há evidência de backend lento nessa execução. Listas completas continuam inadequadas para crescimento. Atraso inicial de 250ms foi identificado no código anteriormente, ainda sem correção. Separar debounce, renderização, remount de layout e consultas de sessão antes de atribuir causa principal.

## Layout implantado
Build frontend concluído; `docker compose ... up -d --no-deps frontend` retornou 0. Playwright: lateral/header em 240px aberta, 72px recolhida. Navegação Clientes permaneceu alinhada durante transição (239,7px ambos). Mobile 390x844: lateral overlay 288px, header x=0, tema visível, sem overflow horizontal. Nenhuma FA na lateral nos três estados. Rolagem e revisão final ainda pendentes.
