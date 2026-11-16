# Correção da navegação entre telas

## Alterações

- DashboardAuthGuard valida contexto na entrada e ao recuperar foco, não por pathname. Navegação autenticada não substitui painel por loading global.
- Bloqueio de assinatura continua imediato por evento, com Configurações acessível e saída para rotas de negócio bloqueada.
- apiRequest emite sessao-expirada para 401 de requisição com token ainda atual, inclusive corpo inválido/vazio. Guard limpa sessão, redireciona e invalida consultas pendentes.
- Respostas de contexto cujo token mudou são ignoradas. 403 comum e 503 não provocam logout.
- Backend, banco, dados, permissões e componentes visuais não foram alterados nesta correção.

## Verificações

- TDD: testes novos falharam inicialmente por desmontagem na navegação e ausência de evento de expiração; passaram após correção.
- `node --test tests/*.test.cjs`: 87 testes passaram, zero falhas.
- `node_modules/.bin/tsc --noEmit`: passou.
- Docker: build e recriação somente do frontend via compose.yml + compose.teste.yml, --no-deps. Build Next.js passou; checagem de tipos feita separadamente porque build a ignora.
- Revisão independente read-only: sem achados acionáveis. Duas lacunas de testes apontadas foram cobertas: parse JSON rejeitado e troca de token durante validação.

## Navegador (Playwright, Docker porta 3000)

Clientes para Projetos, via Link:

- 1280×720: mainX permaneceu 240; nenhum estado Validando sessao observado; zero requisições de usuario-atual durante navegação.
- 390×844: mainX permaneceu 0; nenhum estado Validando sessao observado; zero requisições de usuario-atual durante navegação.
- Antes da correção: 240, 0, 240 no desktop, menu desaparecendo na validação.

Respostas interceptadas apenas no navegador, sem alterar servidor/banco:

- GET clientes com 403 comum: mensagem de erro, token retido e shell presente.
- GET clientes com 503: mensagem de erro, token retido e shell presente.
- GET clientes com 401 e corpo vazio: redirecionou para login e removeu auth_token/auth_user.
- GET clientes com ASSINATURA_BLOQUEADA + contexto simulado suspenso: negócio oculto, token retido, Configurações disponível e retorno a Projetos bloqueado. Este cenário foi executado em contexto isolado e fechado ao terminar.

Página aberta também no navegador integrado do OpenCode em http://127.0.0.1:3000/dashboard/projetos; autenticação desse navegador depende da sessão do usuário.

## Limites

Sem auditoria completa de autorização/isolamento entre empresas nesta tarefa; cenários de erro do frontend simulados, não suspensão real de conta. Sem novas animações nem refatoração ampla do shell. Console possui 404 preexistente de Vercel Analytics; erros HTTP simulados são esperados. Nenhum registro de negócio criado/excluído. Sem Git na raiz, portanto sem commit/push.
