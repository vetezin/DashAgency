# Investigação de saltos — 14/11/2026

## Reprodução e correções incrementais

Testes Playwright em contextos isolados, usando Docker frontend na porta 3000. Nenhuma escrita em dados de negócio.

1. Captura requestAnimationFrame reproduziu main y=101 até 97 em cada navegação. Teste com limite 0,5px falhou com 4px. CSS agora usa apenas opacidade. Repetição: y=97 constante.
2. PerformanceObserver mostrou cards empurrando acesso rápido em 56px ao exibir indicador. Indicador agora permanece durante skeleton, sem revelar total anterior. Empresa tem linha reservada no menu.
3. Teste de altura do painel falhou com crescimento de 70px. Corpo do gráfico agora reserva mínimo de 382px (gráfico 320px, margem 16px e details fechado 46px). Repetição desktop: 1223px antes/depois; mobile: 1727px antes/depois.
4. Menu recolhido reproduziu x=72, 240 e retorno gradual a 72 na navegação. Aplicar preferência em useLayoutEffect sozinho não resolveu: transition de width ainda animava primeira atualização. Removida transição de largura, preservadas transform/visibility mobile. Repetição: xs=[72].
5. Resposta /painel/resumo retida por gate no teste mobile e liberada após medir carregamento. Altura 1727px nos dois estados; reduced motion animationName=none.

## Validação

- 90 testes Node passaram, sem falhas.
- TypeScript --noEmit passou.
- Builds Docker frontend passaram após cada rodada; backend/banco não reconstruídos.
- Revisão independente inicial e complemento sidebar sem achados acionáveis. Limite observado: useLayoutEffect não impede HTML anterior à hidratação, se sidebar for renderizada no servidor.
- Scripts locais de reprodução: .codex-tmp/measure-layout.cjs e .codex-tmp/check-collapsed.cjs. O primeiro está configurado para mobile.

## Recolher e expandir suavemente

- `frontend/components/dashboard/sidebar.tsx`: transição de largura de 200ms habilitada somente após clique no controle. Montagem mantém preferência salva sem animar largura.
- Teste Playwright falhou antes da correção: `Recolher não teve larguras intermediárias`. Após correção, confirmou larguras intermediárias ao recolher e expandir.
- Navegação com menu recolhido manteve `xs=[72]`; movimento reduzido retornou duração de transição `1e-05s`.
- Build Docker frontend passou; suíte Node passou com 95 testes, sem falhas; TypeScript `--noEmit` passou após ajuste.
- Nenhuma alteração em backend, banco ou dados de negócio.

## Limites e pendências

- Categorias mobile ainda muda altura total de main de 747px para 788px: skeleton genérico difere da tabela real de duas linhas e paginação. Topo de main permanece 97px. Não tratado como estabilidade completa.
- Não validados todos os tamanhos de dados, filtros/paginação e modais nesta rodada.
- Testes de API lenta usaram resposta retida pelo teste, sem atraso artificial na aplicação.
- Pasta raiz sem Git; nenhum commit/push.
