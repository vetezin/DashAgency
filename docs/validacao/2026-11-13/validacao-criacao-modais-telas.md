# Validação de abertura dos cadastros

## Escopo e ambiente

Docker existente em http://127.0.0.1:3000. Playwright Chromium, viewports 1280×720 e 390×844. Conta administrativa existente. Nenhum cadastro salvo, comando administrativo confirmado ou dado excluído. Sem alteração de código nesta rodada.

## Resultados

| Cadastro | Apresentação atual | Desktop/mobile |
| --- | --- | --- |
| Cliente | Tela /dashboard/clientes/novo | Abriu; campos renderizados; sem overflow horizontal observado; Cancelar voltou à lista |
| Projeto | Tela /dashboard/projetos/novo | Abriu; campos renderizados; sem overflow horizontal observado; Cancelar voltou à lista |
| Receita | Tela /dashboard/receitas/novo | Abriu; campos renderizados; sem overflow horizontal observado; Cancelar voltou à lista |
| Despesa | Tela /dashboard/despesas/novo | Abriu; campos renderizados; sem overflow horizontal observado; Cancelar voltou à lista |
| Orçamento | Modal | Dentro da viewport; Cancelar e Escape fecharam; dois roles dialog aninhados; foco não restaurado ao botão de criação após Cancelar |
| Serviço | Modal | Dentro da viewport; Cancelar e Escape fecharam; dois roles dialog aninhados; foco não restaurado ao botão de criação após Cancelar |
| Categoria | Modal | Dentro da viewport; Cancelar e Escape fecharam; um role dialog; foco restaurado ao botão de criação após Cancelar |

Nas telas, campos obrigatórios renderizados com atributo required foram inspecionados. Isso não comprova mensagens de validação nem bloqueio de submissão. Nos modais, um passo de Tab permaneceu dentro do diálogo; não equivale a teste completo de ciclo de foco ou leitor de tela.

## Achados

1. Serviços e Orçamentos expõem dois diálogos aninhados para um único cadastro. Snapshot de Orçamentos: dialog "Confirmacao" contendo dialog "Novo orcamento"; Serviços apresenta estrutura equivalente. Semântica deve ser unificada para evitar anúncio/contexto duplicado por tecnologia assistiva.
2. Após Cancelar em Serviços e Orçamentos, document.activeElement não correspondeu ao botão que abriu o cadastro, nos dois tamanhos. Categorias passou na mesma comparação. Precisa investigação específica antes de corrigir.
3. Console apresentou 404 preexistente em /_vercel/insights/script.js. Fora do escopo.

## Critério de apresentação

- Modal: tarefa breve, contexto da lista útil, poucas decisões e volume previsível de conteúdo. Categoria e Serviço simples se encaixam.
- Tela: tarefa longa, seções, dependências, cálculos, composição dinâmica ou necessidade de URL própria. Cliente, Projeto, Receita e Despesa justificam apresentação atual.
- Orçamento: candidato prioritário a tela própria, pois composição de serviços cresce com linhas, quantidades, valores e totais. Recomendação de UX, não defeito funcional nem autorização para migrar.
- Quantidade de campos isolada não define escolha. Considerar esforço, risco de descarte, navegação, acessibilidade e celular.
- Tela própria não implica rascunho ou retomada automática: essas capacidades precisam implementação explícita.

## Limites

Não testados nesta rodada: submissões vazias/inválidas e respectivas mensagens, gravação e persistência, perda de preenchimento ao sair, recarregamento/Voltar do navegador, ciclo completo Tab/Shift+Tab, leitor de tela, teclado virtual/dispositivo físico, orçamento com muitas linhas, demais ações de edição/confirmação e permissões de usuário comum.

As primeiras tentativas automatizadas encontraram ambiguidades de seletores e leitura antes do carregamento. Resultados acima usam rodada posterior que aguardou URL /novo e campos renderizados para telas; modais foram medidos novamente após estabilização. Uma sondagem final de validade sem aguardar URL capturou estado de carregamento e foi descartada; não fundamenta aprovação de validações.

Sem repositório Git na raiz; nenhum commit/push.
