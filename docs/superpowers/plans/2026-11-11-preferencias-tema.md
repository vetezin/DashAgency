# Preferências de tema — plano de implementação

## Objetivo e desenho aprovado na conversa
Alternar claro/escuro azul com Lua/Sol no topo da lateral, perto do nome. Persistência por usuário no banco; preferências dentro do pacote usuario. Reutilizar componentes e API atuais. Sem dependências, sem alterar orçamentos, V01 ou CORS.

Escolha: campo booleano usuarios.modo_escuro, padrão false; DTO e controller específicos dentro de usuario. Alternativa tabela separada desnecessária para uma preferência. Migração aditiva explícita obrigatória (Hibernate validate), numeração sem conflito com outro agente.

## Tarefas
- [x] Backend: testes de leitura/escrita e isolamento autenticado, DTO validado, serviço e controller GET/PUT /api/usuario/preferencias com {modo_escuro:boolean}; V03 aditiva aplicada somente ao banco de teste após autorização e backup .codex-tmp/antes-v03.dump. Agente backend: 73 testes executados, 10 ignorados, zero falhas.
- [x] Frontend: controle reutilizável no topo da lateral; carregar preferência ao montar após autenticação; atualizar tema global e persistir via API; bloquear cliques durante gravação, reverter e informar falhas. Sem cache global que vaze preferência entre usuários. Playwright com API simulada: alternância, reload, rollback e aviso em PUT 500; mobile 390 sem overflow.
- [x] CSS: tokens escuros azul-marinho, contraste em formulários, tabelas e modais, preservar claro.
- [x] Verificar Maven e TypeScript, revisar alterações; verificar navegador se versão atualizada acessível. Registrar limitações de implantação sem confundir imagem Docker antiga com código novo.

## Implantação e validação real (2026-11-12)
- Stack Docker atualizada: V02 (Orçamentos) aplicada pelo agente correspondente e V03 aplicada previamente com backup `.codex-tmp/antes-v03.dump`; backend/frontend reconstruídos e recriados.
- Playwright em localhost:3000 (conta `audit.e2e.local`): alternar tema, recarregar, logout/login restaurando escuro; isolamento entre contas confirmado (`audit.api.1111b` permaneceu claro); voltada ao claro no fim.
- API real `GET/PUT /api/usuario/preferencias` retornou 200 com modo_escuro conforme cada estado.
- Orçamentos: listagem 200; criação via API 201; UI de criação retorna 422 por não enviar `data_emissao` (contrato novo de Orçamentos; escopo do outro agente).
- Limitação: concorrência real no banco não exercida; testes de integração Java continuam ignorados.

## Riscos e verificações
Usuário inexistente não deve ser criado. ID somente da autenticação. Ausência de token deve rejeitar API. Booleano ausente/nulo rejeitado. Troca de conta não deve herdar tema. Migração deve preceder backend atualizado. Sem Git identificado; nenhum commit possível.

## Ajustes UI/UX (2026-11-12, parte 2)
- Login: mensagem unica 'Credenciais invalidas.' (backend 'Credenciais invalidas.' + frontend fixa); teste ajustado primeiro (vermelho), suite 136 testes 0 falhas.
- Header: botao 'Minha conta' removido; menu fica somente com Configuracoes.
- Lateral refeita: sem FinAgency/Gestao da agencia; topo MINHA CONTA + nome + empresa vinculada; recolher/expandir persistido em localStorage.sidebar_expandida; larguras 240px aberta / 72px recolhida; ControleTema compacto (erro como ponto com tooltip).
- Imagens Docker reconstruidas e containers recriados; backend subiu sem erro de schema.
- Validacao Playwright (localhost:3000, audit.e2e.local): login invalido mostra exatamente 'Credenciais invalidas.'; lateral 240/72px com tooltips recolhida, estado persiste apos reload; tema escuro alterna, persiste apos reload e voltou ao claro no fim; mobile 390 overlay 288px sem toggle desktop; sem overflow horizontal.

### Correcao do cabecalho da lateral (2026-11-12)
- Causa: avatar, nome, switch de tema e botao de recolher disputavam a mesma linha; com 240px o nome ficava espremido.
- Ajuste: switch de tema passou para linha propria abaixo do bloco MINHA CONTA/nome/empresa; expandido ocupa 100% da linha com sol - texto - lua; recolhido vira icone 36x36 no desktop e segue por extenso no mobile (largura mobile e fixa).
- Validacao Playwright (localhost:3000): aberta 240px sem sobreposicao (nome visivel, switch 207px), recolhida 72px com switch 36x36, mobile 390px com switch 255px e sem overflow; tema alterna escuro/claro nos dois estados. Unico erro de console: 404 do script de analytics Vercel (preexistente, fora do escopo).
