# Dashboard mensal — design aprovado

Data: 2026-11-12. Aprovação e execução autorizadas pelo usuário na delegação desta tarefa; substitui as opções ainda não aprovadas do relatório de investigação.

## Comportamento

- Preservar identidade visual, quatro cards e nomes: Receita mensal, Despesas mensais, Lucro líquido, Margem de lucro.
- Todos os indicadores financeiros usam parcelas não canceladas com vencimento entre dia 1 do mês atual e hoje, inclusive. Incluir recebidas/pagas e pendentes. Somar `valor`, nunca `valorTotal`.
- Lucro líquido mantém nome aprovado, mas representa diferença dos lançamentos por vencimento, não lucro contábil. Margem = diferença / receitas × 100, duas casas HALF_EVEN; receita zero resulta em indisponível.
- Gráfico de duas linhas: receitas e despesas acumuladas diariamente, incluindo dias sem lançamentos, até hoje. Não mostrar futuro ou meses anteriores. Referência de calendário: America/Sao_Paulo, calculada no backend.
- Aviso visível: valores por vencimento, não datas efetivas de caixa. Período explícito.
- Acesso rápido em faixa compacta abaixo dos cards e antes do gráfico. Manter destinos atuais; layout responsivo.
- Skeleton existente durante carregamento; erro explícito com tentar novamente, sem zeros falsos; vazio explícito quando não há lançamentos. Tabela diária acessível e tooltip com dinheiro exato.

## Dados e segurança

Reutilizar GET `/api/painel/resumo` e alias existente, sem depender de listagens/paginação. Empresa exclusivamente do principal autenticado, filtrada no banco junto com vínculos. Agregar separadamente receitas/despesas por dia em BigDecimal; gerar calendário e acumulados no serviço. Resposta preserva campos anteriores e adiciona início/fim/série diária; remover dados demonstrativos (distribuições vazias e comparação indisponível). Sem gravações, migração, alteração de baixa ou novas dependências. Strings decimais permanecem exatas; converter para number somente coordenadas do gráfico.

## Direção visual

Reutilizar tokens existentes de primary, accent, border, foreground e muted-foreground; tipografia e cards atuais. Linha de receita em primary e despesa em tom contrastante de despesas; legenda textual além da cor. Faixa de atalhos torna rotina acessível sem competir com série. Sem redesign, novas fontes ou animação obrigatória.

## Fora do escopo

Seletor de mês, caixa realizado, rankings, comparações, novas regras de baixa, page/size, modais, Docker/deploy, servidores, instalação e commits. Validação de navegador e banco real ficam para sessão principal após implementação.
