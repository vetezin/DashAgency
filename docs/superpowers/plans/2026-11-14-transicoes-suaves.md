# Transições suaves — plano

## Desenho aprovado

Entrada do conteúdo: fade e deslocamento vertical de 4px em 160ms; menu/cabeçalho imóveis. Chegada dos dados: fade de 140ms em tabelas compartilhadas, valores dos cards e gráfico. Sem cascata, timers, dependências, atraso de API ou mudanças de sessão. Movimento reduzido desativa os efeitos. Manter esqueletos existentes; não impor altura fixa a listas de tamanho variável.

## Reabertura após relato de saltos

Experimento anterior não aprovado visualmente pelo usuário. Medição por frame revelou deslocamento intencional de 4px, cards sem reserva de indicador, gráfico com 70px de diferença e menu recolhido com salto lateral de 168px. Correções e testes incrementais em `docs/validacao/2026-11-14/saltos-layout.md`. Entrada agora somente fade; reserva dimensional no resumo; preferência do menu aplicada antes da pintura, sem transição de largura. Resta investigar altura de Categorias mobile (+41px). Não considerar estabilidade global concluída.

## Execução anterior

- [x] Teste de contrato das classes, durações e preferência de movimento reduzido; observar falha inicial.
- [x] CSS e classes nos componentes compartilhados/layout e gráfico do resumo; sem transformar ancestral de modais fixos.
- [x] Suíte frontend, TypeScript, revisão e build somente frontend Docker.
- [x] Playwright desktop/mobile: animações, estabilidade lateral, dados, movimento reduzido e modal. Registrar evidências.

Sem Git na raiz; preservar correções anteriores e não criar commit. Execução direta conforme autorização para testar.
