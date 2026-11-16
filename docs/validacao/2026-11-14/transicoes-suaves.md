# Transições suaves

Aplicado CSS sem dependências: entrada do main com opacidade e deslocamento relativo 4px por 160ms; fade 140ms em DataTable, valores de StatCard e gráfico financeiro. Sem transform no ancestral de diálogos fixos, sem timers, sem atrasos de rede, sem animação individual por linha. Menu/cabeçalho fora do efeito. Movimento reduzido desativa ambas animações. Esqueletos existentes preservados; sem impor altura fixa artificial para listas variáveis.

## Evidências

- Dois testes de contrato inicialmente vermelhos, depois verdes.
- Suíte frontend: 89 passaram, zero falhas.
- TypeScript --noEmit: passou.
- Build Docker Next.js passou; somente frontend recriado, --no-deps.
- Revisão independente estática sem achados concretos.
- Playwright via contexto isolado, Docker porta 3000: Clientes para Projetos em 1280×720 e 390×844 gerou animationstart dashboard-page-enter 0.16s no MAIN e dashboard-data-enter 0.14s no DIV; mainX 240/0 respectivamente; sem overflow horizontal.
- Movimento reduzido: animationName none no main e nos dados.
- Modal Categoria em 390×844 com movimento reduzido: dentro da viewport; Escape fechou; sem overflow horizontal.
- Página aberta no navegador integrado para avaliação pelo usuário.

Primeira tentativa mobile não abriu menu antes do Link e expirou; repetição com Abrir menu passou. Nenhum cadastro salvo/excluído. Sem alteração de API, sessão ou backend nesta tarefa. Sem Git na raiz; sem commit/push.

Limites: percepção estética depende da avaliação do usuário. Não houve benchmark de desempenho em dispositivo físico nem animação dedicada para todos os blocos customizados fora dos componentes compartilhados. Alturas variáveis não são animadas.
