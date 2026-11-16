# Validação E2E — Autenticação, Serviços e Superadmin

## Escopo e ambiente

Validação interativa com Playwright. Banco consultado por comando dentro do container existente. Containers: ahri-tech-frontend-1 (3000), ahri-tech-backend-1 (8000), ahri-tech-db-1 (15433).

Foi descoberto frontend local concorrente iniciado durante tentativa anterior desta sessão. Processo e descendentes foram encerrados. Evidências iniciais em localhost não comprovam frontend Docker. Após encerramento, login e consultas principais foram repetidos em http://127.0.0.1:3000, exclusivamente no listener Docker. Cadastro e composição descritos abaixo foram executados antes dessa correção; não devem ser classificados como E2E Docker exclusivo.

## Banco

- admin existente, ID 16, ativo, perfil proprietario.
- Concessão superadmin ativa em concessoes_plataforma.
- Nenhuma inserção de usuário, redefinição de senha ou mudança de permissão.

## Autenticação

Repetida no Docker:
- Envio vazio: usuário e senha obrigatórios; mensagem nativa “Preencha este campo.”.
- Credenciais inexistentes: POST /backend-api/api/autenticacao/entrar retornou 401; mensagem “Credenciais inválidas.”; permaneceu em /login.
- admin com credencial fornecida: POST retornou 200; /dashboard abriu.
- Logout havia sido validado no frontend local; redirecionou para /login.

## Serviços

Executados por cliques e preenchimentos antes da correção de origem:
- Listagem inicial 200.
- Nome vazio bloqueado por obrigatoriedade.
- Cadastro “Validação E2E 20261113”, descrição “Registro de teste E2E autorizado.”, preço 150,50, ativo: POST 201; listagem posterior 200 e R$ 150,50.
- Nome preenchido e preço -1: alerta “Informe um preço entre 0 e 9999999999,99, com até 2 casas decimais.”.
- Preço 1.234: mesmo alerta.
- Preço vazio: “Preencha este campo.”.
- Busca sem correspondência: “Nenhum serviço corresponde aos filtros.”; zero registros.
- Formulário inválido cancelado; nenhum segundo serviço criado.

Repetido no Docker:
- /dashboard/servicos abriu e exibiu serviço persistido com preço R$ 150,50 e status Ativo.

Não validados: edição persistida, desativação/reativação, todos os limites máximos e comportamento com múltiplas páginas.

## Composição 1..N

Composição existe em Orçamentos, não no cadastro do catálogo de Serviços.

Validado no frontend local conectado ao backend Docker:
- Sem itens: aviso de necessidade de ao menos um serviço.
- Adição de primeira linha: quantidade 1, unitário 150.50, subtotal R$ 150,50.
- Quantidade 2.5: subtotal R$ 376,25.
- Segunda linha: R$ 150,50; total R$ 526,75.
- Reordenação e remoção de ambas as linhas executadas.
- Orçamento cancelado, sem criação persistida.

Não comprovados neste E2E: bloqueio de submissão sem itens com demais campos válidos, persistência de orçamento, recálculo no servidor e limites de precisão da composição.

## Superadmin

Repetido no Docker:
- Configurações exibe Administração da plataforma para admin.
- Empresas: GET /api/administracao/empresas?page=1&size=20, 200.
- Assinaturas: GET /api/administracao/assinaturas?page=1&size=20, 200.
- Auditoria: GET /api/administracao/auditoria?page=1&size=20, 200.
- Listagem de assinaturas mostra 15 registros; empresa 16 com assinatura ativa e acesso Liberado.
- Modal Ativar assinatura da empresa 1 aberto sem confirmar mutação.
- Defeito de viewport reproduzido em Docker, ver abaixo.

Antes da correção da origem:
- Motivo vazio bloqueado por obrigatoriedade.
- Escape fecha modal.

Nenhuma assinatura ou situação de empresa foi alterada.

Não validados: conta comum, ausência da aba para conta comum e 403 administrativo autenticado sem concessão. Credencial de conta comum não disponível; não foi criada nem alterada outra conta para contornar essa falta.

## Defeitos e limitações

### Modal administrativo excede viewport

Viewport 1280x720. Modal Ativar assinatura: top -40px, bottom 760px, height 800px. Botão fechar medido em y=-23px na reprodução inicial. Cliques em Cancelar e Fechar modal falharam com “element is outside of the viewport”. Escape permite fechar. Reprodução de dimensões confirmada no Docker. Sem correção de código nesta tarefa.

### Recurso de analytics ausente

Console Docker registrou 404 para /_vercel/insights/script.js. Também registrou 401 esperado do teste de credenciais inválidas. Nenhuma exceção JavaScript adicional foi reportada nessa leitura de console.

### Navegador integrado

Aberta aba no Review em http://127.0.0.1:3000/login. Snapshot integrado veio truncado e omitiu campos; não foi usado como evidência de autenticação. Interações comprovadas foram feitas no Playwright.

## Dados e arquivos

- Dado persistido: serviço “Validação E2E 20261113”. Mantido para rastreabilidade; não excluído.
- Código da aplicação: sem alteração deliberada.
- Relatório: docs/validacao/2026-11-13/relatorio-e2e.md.
- Capturas automáticas: C:/Users/Victor/.config/opencode/mcp-artifacts/playwright/.
- Testes isolados anteriormente relatados: 17 aprovados; não foram reexecutados nesta etapa e não substituem E2E.
- Sem commit ou push. Workspace informado pelo ambiente como não sendo repositório Git.

## Conclusão

Validação parcial com evidências reais. Login, leitura do serviço persistido e consultas superadmin comprovados em Docker. Defeito de modal confirmado. Suite completa não aprovada: autorização de conta comum e outros cenários listados permanecem pendentes.
