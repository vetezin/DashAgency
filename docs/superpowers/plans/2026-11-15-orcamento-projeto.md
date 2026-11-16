# Fase 1 — orçamento para projeto

Escopo aprovado na conversa; usuário solicitou execução imediata. Relatório final somente no chat.

## Contratos aprovados
- Orçamento exige cliente; status pendente/aprovado/reprovado; sem validade.
- valor_sugerido calculado pelos itens e valor_final negociado. Aprovação bloqueia qualquer edição.
- Conversão POST /api/orcamentos/{id}/projeto com nome e descricao editáveis; herda cliente, valor_final como receita_prevista e cópias independentes dos itens.
- Origem opcional e única no projeto; orçamento gera no máximo um projeto, inclusive após cancelamento.
- Conversão atômica com bloqueio e restrição única; sem receitas automáticas ou alteração de lançamentos existentes.
- Projeto convertido nasce ativo; manual planejado. Cliente e origem do convertido bloqueados.
- Cancelamento exige motivo de pelo menos 50 caracteres aparados; sem reabertura. Preservar convertidos contra exclusão.
- Qualquer usuário autenticado da empresa pode criar projeto manual e converter. Outras permissões mantidas.
- Redirecionar ao projeto; ação Ver projeto após conversão.
- Fase 2: editor/visualização de serviços no projeto e execução; não implementar agora.

## Arquitetura
Spring Boot/JPA por funcionalidade e frontend Next existentes. Manter servicos e orcamento_servicos; criar projeto_servicos. Migration SQL V08 assistida, sem inicialização automática. Sem dependências novas. Diretório não é repositório Git.

## Plano de execução
- [x] Backend: DTOs/modelos/regras/endpoints e testes de contrato, isolamento, imutabilidade e conversão.
- [x] Frontend: campos cliente/valores/status, fluxo conversão, Ver projeto, cancelamento e bloqueios; testes/typecheck/build.
- [x] SQL: V08 transacional validada no descartável e aplicada ao Docker ativo ahri-tech-db-1, dashboard_db, após inventário V01–V07 e backup .codex-tmp/dashboard-before-v08.dump. Destino confirmado pelo usuário como Docker de produção; configuração efetiva compose.yml + compose.teste.yml, volume dashboard_postgres_teste_data.
- [x] Integrar contratos, executar testes, revisão independente e validação navegador.

## Review Focus
Conversão concorrente; cliente/serviço de outra empresa; edição de aprovado; cancelamento indireto via atualização; monetários sem perda decimal.

## Evidências parciais
- V01–V08 aplicadas em PostgreSQL 16 descartável, container dashboard-fase1-test, porta loopback 15434.
- Teste SQL passou: isolamento de cliente, origem única, justificativa mínima, cópias independentes e preservação da origem por FK.
- Legado sem cliente: V08 abortou e reverteu integralmente, preservando orçamento e histórico V01–V07.
- Legado com cliente inferível por receita: valores e vínculos financeiros preservados; status ativo convertido em pendente, sem aprovação automática.
- Revisão independente SQL: sem achados acionáveis. Bloqueio de legado sem cliente permanece intencional.
- Backend: Maven offline executado pela sessão principal; 336 testes, zero falhas/erros, 1 ignorado pela condição existente; integração PostgreSQL incluída.
- Frontend: 105 testes passaram; TypeScript sem erros; build Next concluído, código de saída zero. Typecheck executado separadamente porque build do projeto ignora erros de tipos por configuração preexistente.
- Revisão integrada: dois P2 corrigidos no frontend (motivo persistido no PUT de cancelado; limite de nome da conversão 120); regressões passaram.
- Smoke API real passou: valores comerciais, aprovação imutável, conversão, duplicidade 409, cancelamento, bloqueio de reabertura/exclusão e origem preservada.
- Playwright passou: login, orçamento com serviço e valor negociado, aprovação, conversão ajustando nome/descrição, redirecionamento, cliente bloqueado, motivo obrigatório, cancelamento, edição posterior preservando motivo e ação Ver projeto. Console sem erros/avisos.
- Resultado aberto no navegador do aplicativo em http://localhost:13001/dashboard/orcamentos, com fixture descartável.
- Nenhum commit: diretório sem repositório Git. Nenhum push. Fase 2 não iniciada.

## Banco
Conexão configurada localhost:5432/dashboard_db, usuário dashboard_user. Autenticação rejeitada com credenciais locais de backend e Docker. Nenhuma alteração no destino realizada. Containers ativos ahri-tech pertencem a outro projeto e não serão utilizados.
