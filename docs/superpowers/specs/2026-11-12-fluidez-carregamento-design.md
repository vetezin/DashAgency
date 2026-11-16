# Fluidez e carregamento — escopo aprovado

Usuário aprovou execução em 2026-11-12 após esclarecer: qualquer área aguardando API deve ter skeleton. Ações de escrita mantêm indicador no botão; não apagam formulário. Páginas estáticas não simulam carregamento.

## Contrato
Trocar somente pagina/tamanho por page/size nas URLs e JSON das seis listagens, mantendo base1, padrão20, máximo100, demais campos portugueses e regras atuais. Coordenar consumidores e testes. Sem renomear banco ou textos de interface.

## Modais
Entrada discreta de120–150ms, zoom98% a100%, apenas opacity/transform, fundo escurecido sem blur, preferência reduced-motion respeitada. Preservar fechamento/Escape e comportamento dos formulários.

## Skeletons
Reutilizar Skeleton existente; cobrir autenticação, listagens, totais, formulários de edição/criação que consultam API, opções de combos, dados de empresa e preferência de tema. Layout próximo ao resultado final, regiões independentes, sem bloquear navegação nem criar espera mínima. Erro/vazio não são carregamento; dados antigos não devem aparecer como atuais enquanto consulta correspondente carrega.

## Abordagem
Preferida: componentes compartilhados pequenos para tabela/formulário/cards e integração nos estados reais de carregamento. Evitar biblioteca nova e skeleton global que esconda toda página a cada consulta. Alternativa instantânea sem animação foi descartada em favor da entrada curta aprovada.

## Restrições
Sem instalações, sem alterações destrutivas, preservar dados demonstrativos e mudanças anteriores. Validar Docker localhost:3000; sem3001. Diretório sem Git: sem worktree/commit/push.
