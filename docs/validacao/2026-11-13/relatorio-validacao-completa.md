# Validação ampliada — frontend e cruzamento de dados

## Resultado

Rodada interativa executada em todas as áreas principais. Não equivale à aprovação integral do sistema: há funcionalidade não implementada, defeito de modal e cenários pendentes explicitados abaixo. Nenhuma correção de código nesta rodada.

Ambiente: Docker existente, http://127.0.0.1:3000; backend 8000; PostgreSQL publicado em 15433. Playwright para cliques/preenchimentos, inspeção de rede e console; SQL somente leitura para confronto. Relatório inicial em `relatorio-e2e.md` distingue testes anteriores feitos no frontend local daqueles repetidos no Docker.

## Resultados por área

### Login
- No Docker: vazio bloqueado; credencial inválida retorna 401 e mensagem; admin autorizado retorna 200 e abre Dashboard.
- Admin já existente; nenhuma criação, troca de senha ou alteração de concessão.
- Logout desta rodada Docker não repetido; evidência anterior pertence ao frontend local.

### Clientes
- Listagem; cinco mensagens obrigatórias no envio vazio; criação e edição persistidas.
- Cliente 78, Contato E2E 20261113 / Cliente E2E 20261113; dados sintéticos.
- Clicar na linha abre edição, não página de detalhes financeiros.
- Edição de observações: PUT 200; resposta posterior confirma texto atualizado.
- Busca `ZZZINEXISTENTEZZZ`: zero registros e mensagem adequada.
- Atenção: `SEM-RESULTADO-E2E` retorna cliente porque busca também extrai dígito 2 e pesquisa documento. Hipótese inicial de defeito foi descartada após inspeção e contraste sem dígitos. Comportamento pode surpreender usuário, mas não foi classificado como defeito confirmado.
- Paginação de página única: Anterior/Próxima desabilitados.

### Projetos
- Obrigatoriedade de nome/cliente; criação do projeto 32 vinculado ao cliente 78.
- Receita prevista 1000,00; custo previsto 400,00; lista mostra resultado previsto 600,00. Não confundir esse resultado previsto com lucro realizado do Dashboard, 750,00.
- Alteração inline para Em andamento; banco armazena status `ativo`.
- Busca sem correspondência retorna zero e mensagem adequada.
- Não executada edição completa de descrição/valores do projeto.

### Categorias
- Nome obrigatório no cadastro; criadas categorias de receita e despesa.
- Formulários financeiros oferecem categoria do tipo correto; receita sem categoria ativa direcionou cadastro.
- Filtro Receitas efetivamente mostra somente categoria de receita após carregamento.
- Totais finais: receita 5 lançamentos / 1476,26; despesa 4 lançamentos / 350,01. Coincidem com soma das parcelas no banco, não soma repetida de `valor_total`.
- Não executadas edição, desativação e exclusão de categorias.

### Serviços
- Serviço 1 mantido a 150,50, ativo.
- Repetidos no Docker: listagem, edição persistida da descrição, rejeição de preço `1.234` com alerta específico, desativação confirmada, filtro Inativos e reativação confirmada; banco final ativo=true.
- Cadastro, obrigatoriedade, preço negativo/vazio e busca sem resultado pertencem à rodada inicial no frontend local conectado ao backend Docker. Não são evidências de repetição Docker exclusiva.
- Alteração do catálogo não gerou receita automaticamente.

### Orçamentos
- No Docker, demais campos válidos e composição vazia: submissão bloqueada com `Acrescente pelo menos um servico ao orcamento.`.
- Criado orçamento 30, ativo, emissão 13/11/2026, descrição Orcamento integrado E2E 20261113.
- Composição persistida: serviço 1, quantidade 2,5, unitário 150,50, total 376,25.
- SQL: valor_total=376.25; soma quantidade×unitário=376.25000.
- Orçamento passou a estar disponível no formulário de receita; receita 47 persistiu orcamento_id=30.
- Seleção de orçamento não preenche automaticamente descrição/valor; preenchidos manualmente. Não classificado como defeito sem requisito desse automatismo.
- Composição com duas linhas/reordenação/remoção foi exercitada anteriormente no frontend local; não repetida integralmente Docker. Não executada adulteração de payload para provar recálculo servidor nem edição do orçamento com receita vinculada.

### Receitas
- Obrigatoriedade: descrição, projeto, categoria, valor e data.
- Receita 43: 1000,01, recebida, vencimento 13/11/2026. Data editada pela UI; banco confirma.
- Cliente derivado do projeto: receita.cliente_id=78 e projeto.cliente_id=78.
- Alteração inline Recebida para Cancelada: Dashboard excluiu receita; receita mensal 0,00, despesa 250,01, lucro -250,01, margem sem receita. Restaurada para Recebida; banco confirma.
- Parcelamento de 100,00 em 3: IDs 44–46; valores 33,34 + 33,33 + 33,33; vencimentos 31/01/2027, 28/02/2027 e 31/03/2027. Soma 100,00; cada registro conserva valor_total=100,00 sem triplicar card.
- Antes da receita vinculada, card geral 1100,01, recebido 1000,01, a receber 100,00. Filtro Pendente: 3 parcelas e total 100,00.
- Receita vinculada 47: 376,25, pendente, vencimento 13/01/2027, orçamento 30/projeto 32/cliente 78.
- Busca sem correspondência: tabela vazia e cards filtrados zerados.

### Despesas
- Obrigatoriedade equivalente; despesa 36: 250,01, paga, vencimento editado para 13/11/2026.
- Mesmo projeto, categoria exclusiva de despesa.
- Parcelamento de 100,00 em 3: IDs 37–39; 33,34 + 33,33 + 33,33; datas 31/01, 28/02 e 31/03/2027; banco confirma.
- Filtro Pendente: somente 3 parcelas; total e a pagar 100,00, pago 0,00.
- Busca inexistente combinada com Pendente: zero registros e cards zerados.
- Não executada transição Paga/Cancelada/Pendente da despesa.

### Dashboard e cruzamentos
- Período exibido: 01/11/2026 a 13/11/2026, por vencimento. Banco em 14/11 UTC; fuso empresarial explica diferença, não defeito.
- Lançamentos inicialmente em 14/11 ficaram fora. Editados para dia 13, passaram a integrar totais.
- Resultado final desktop e mobile: receita 1000,01; despesa 250,01; lucro 750,00; margem 75,00%.
- Parcelas futuras e receita de orçamento futura não alteraram período atual.
- Gráfico habilitado com dados; não conferido cada ponto diário individualmente.

### Relatórios
- Navegação abre, mas área informa `Nenhum relatorio disponivel` e integração futura com filtros/agregações reais.
- Funcionalidade ausente. Não há relatório operacional para cruzar ou aprovar.

### Configurações e Superadmin
- Empresa carrega Ahri tech e fuso Brasília; nenhuma alteração sensível salva.
- Usuário, Notificações, Segurança e Integrações inspecionadas: perfil não conectado, preferências futuras, controles de senha/2FA desabilitados e nenhuma integração real conectada.
- Superadmin visível para admin; Empresas, Assinaturas e Auditoria retornam 200; 15 assinaturas; empresa 16 ativa/liberada. Nenhuma assinatura, empresa ou concessão alterada.
- Credencial de usuário comum indisponível: ocultação da aba e 403 autenticado sem concessão permanecem não testados.

## Defeitos confirmados

1. **Modal administrativo fora da viewport:** 1280×720; modal de 800px, top=-40 e bottom=760. Cancelar/Fechar falham com `element is outside of the viewport`; Escape fecha. Reprodução Docker. Detalhes no relatório inicial.
2. **Analytics ausente:** GET `/_vercel/insights/script.js` retorna 404.

Console ao fim: somente 404 acima e 401 esperado do login inválido; nenhuma exceção JavaScript adicional reportada na leitura.

## Frontend transversal e limites

- Navegação desktop entre todas as áreas principais executada.
- Mobile 390×844: menu recolhido, Abrir menu funcionou e permitiu navegar ao Dashboard; largura do documento=390, sem overflow horizontal nessa tela; totais legíveis no DOM.
- Não equivale a auditoria visual completa: tabelas, todos os formulários/modais mobile, teclado/leitor de tela e múltiplos navegadores não percorridos integralmente.
- Dados insuficientes para navegação entre páginas; não criadas dezenas de registros só para paginação.
- Nenhuma exclusão executada. CRUD destrutivo, conflitos de exclusão e duplicidade de cadastro permanecem pendentes.
- Limites monetários máximos, datas inválidas, precisão extrema, filtros combinados completos, isolamento entre empresas e usuário comum não aprovados por esta rodada.
- Navegador integrado aberto no login; autenticação/interações comprovadas são do Playwright.

## Rastreabilidade

Dados mantidos, todos identificados E2E: cliente 78; projeto 32; duas categorias; serviço 1; orçamento 30; receitas 43–47; despesas 36–39. Receita 43 recebida, despesa 36 paga; demais lançamentos pendentes/futuros. Serviço reativado. Nenhum dado preexistente excluído.

Evidências automáticas: `C:/Users/Victor/.config/opencode/mcp-artifacts/playwright/`, rodada UTC 2026-11-14T00-46 até 00-56 aproximadamente. Referências de rede relevantes: PUT cliente 314 (200), busca cliente 319 (200), PUT serviço 365 (200). Consultas SQL de leitura confrontaram vínculos, status, datas, composição e somas.

Arquivos desta validação: relatório inicial, este relatório e plano de acompanhamento. Sem alteração deliberada no código. Sem build/testes unitários reexecutados: foco E2E na aplicação Docker existente. Sem commit/push; workspace informado como não sendo repositório Git.
