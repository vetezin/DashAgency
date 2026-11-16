# Mapeamento consolidado dos ajustes do sistema

## Objetivo
Consolidar pedidos da conversa sem confundir planejamento, código alterado e versão disponível no Docker. Este documento mapeia escopo; não representa implementação concluída.

## 1. Login
**Pedido:** mostrar somente “Credenciais inválidas.” quando credenciais forem rejeitadas.
**Pontos:** frontend/app/login/page.tsx; backend/src/main/java/com/agencia/financeiro/autenticacao/service/AutenticacaoService.java; CadastroDelegadoTest.java.
**Situação:** implementado e validado anteriormente no Docker. Preservar durante tradução dos contratos.
**Aceite:** usuário inexistente, inativo ou senha incorreta não revelam qual informação está errada; interface mostra mensagem única.

## 2. Menu lateral e tema
**Pedidos:** lateral mais estreita; expandir/recolher; remover FinAgency/Gestão da agência; remover botão Minha conta do header, mantendo Configurações no menu; identificação MINHA CONTA, nome e empresa vinculada; controle de tema abaixo da identificação; remover logo FA.
**Pontos:** frontend/components/dashboard/sidebar.tsx, header.tsx, preferencias-tema.tsx.
**Situação:** larguras 240px/72px, expansão persistida, identificação, remoção dos textos/botão e tema abaixo foram implementados e validados anteriormente. FA removida e ausência validada no Docker nos três estados.
**Aceite restante:** nenhuma logo FA na lateral aberta, recolhida ou mobile; identificação continua legível; tema não compete com nome; controles acessíveis; preferência por usuário preservada após reload/login.
**Preservar:** overlay mobile, fechamento por Escape, foco, ausência de overflow e Configurações no menu.

## 3. Espaço indevido entre lateral e header/conteúdo
**Pedido:** eliminar espaço visível em cada página.
**Causa confirmada:** layout.tsx ainda reserva lg:pl-72 (288px), mas lateral mede 240px aberta/72px recolhida. Medição no Docker: header começa em 288px em ambos os estados.
**Pontos:** frontend/components/dashboard/layout.tsx e sidebar.tsx.
**Situação:** implantado no Docker: sidebar.tsx sticky/shrink-0 no desktop, reserva fixa removida em layout.tsx. Playwright confirmou bordas coincidentes 240/72px e overlay mobile sem overflow.
**Aceite:** borda esquerda do header coincide com borda direita da lateral nos dois estados; mobile não reserva espaço para lateral fechada; conferir navegação entre páginas e rolagem.

## 4. Português em todos os contratos da API
**Pedido explícito:** requisições E respostas em português, não somente texto visível.
**Abrangência:** rotas, parâmetros, campos JSON de entrada e saída, status de domínio, mensagens de sucesso/erro/validação e documentação de contrato. Frontend atualizado junto ao backend.
**Exemplos confirmados em código:**
- /clients -> /clientes; /projects -> /projetos; search -> busca.
- company_id -> empresa_id; client_id -> cliente_id.
- name -> nome; company_name -> nome_empresa; phone -> telefone.
- document -> documento; address -> endereco; notes -> observacoes.
- is_active -> ativo; created_at -> criado_em; updated_at -> atualizado_em.
- expected_revenue -> receita_prevista; expected_cost -> custo_previsto; description -> descricao.
- active/inactive/all -> ativo/inativo/todos nos filtros pertinentes.
- planned/paused/completed/cancelled -> planejado/pausado/concluido/cancelado nos domínios pertinentes; decidir tradução semântica de active de projeto conforme regra existente.
**Famílias afetadas:** autenticação/cadastro/sessão; empresa/usuário/assinatura/plano quando expostos; clientes; projetos; categorias; receitas; despesas; orçamentos; indicadores/relatórios quando existirem contratos ativos.
**Pontos:** DTOs, controllers, enums, tratamento global de exceções e segurança em backend/src/main/java/com/agencia/financeiro; frontend/lib/*.ts; páginas, formulários, guard e consumidores da sessão.
**Compatibilidade:** respostas canônicas apenas em português, sem duplicação de campos; aliases de entrada legados existentes podem ser preservados. Sessões antigas precisam ser tratadas com segurança.
**Não traduzir cegamente:** HTTP GET/POST, Authorization/Bearer, APIs de bibliotecas, palavras reservadas, formatos padronizados; id, email e status podem permanecer. Não exigir renomeação física de banco nem de arquivos internos para traduzir contrato.
**Risco principal:** perfil/status persistido e autenticação. Traduzir representação externa não deve romper permissões ou registros existentes.
**Aceite:** todas as famílias ativas auditadas; JSON e filtros portugueses usados pelo frontend; erros portugueses; nenhum campo inglês de negócio residual nas respostas mapeadas; CRUD/autorização continuam corretos.
**Situação:** planejado, não implementado. Inventário exaustivo campo a campo ainda necessário antes da migração.

## 5. Paginação real
**Pedido:** respostas de consultas/listagens paginadas.
**Proposta registrada:** pagina base 1, tamanho padrão 20 e máximo 100; filtros em português; envelope itens/pagina/tamanho/total_itens/total_paginas.
**Abrangência inicial:** listagens de clientes, projetos, categorias, receitas, despesas e orçamentos. Endpoints de detalhe/autenticação não são listas e não recebem envelope de paginação.
**Pontos:** repositories, services, controllers e DTO de página; frontend/lib; tabelas, filtros e formulários com combos. Reutilizar componente de paginação existente se adequado (frontend/components/dashboard/filters.tsx).
**Aceite:** consulta limitada no banco, não recorte em memória; ordenação estável; filtros antes da paginação; navegação anterior/próxima e totais; reset ao mudar filtro; erro português para pagina/tamanho inválidos; isolamento por empresa.
**Regressões obrigatórias:** seleção de registro além da primeira página; exclusão do último item; página vazia/fora do intervalo; indicadores e totais financeiros nunca calculados apenas sobre itens da página.
**Situação:** planejado, não implementado. Clientes e Projetos confirmadamente retornam listas completas no contrato atual.

## 6. Desempenho ao trocar de tela
**Pedido:** tornar carregamentos mais leves.
**Evidência de código:** Clientes aplica espera de 250ms também na consulta inicial. Isso é candidato a melhoria, não diagnóstico completo da lentidão.
**Medir:** tempo de navegação, duração/quantidade de chamadas, volume JSON, chamadas repetidas e comportamento em retorno à tela; distinguir frontend, backend e banco.
**Abordagem:** baseline antes; paginação; primeira consulta imediata e debounce somente para digitação quando aplicável; eliminar duplicação e respostas obsoletas comprovadas; avaliar consultas pesadas apenas com evidência.
**Aceite:** comparação antes/depois reproduzível, sem número de ganho inventado; filtros rápidos não exibem resposta antiga; nenhum cache cruza usuário/empresa.
**Situação:** diagnóstico de desempenho ainda pendente. Não há causa principal nem ganho comprovado.

## 7. Orçamentos — pendência conhecida separada
**Contexto:** módulo/API disponíveis em validação anterior. Criação pela interface retornou 422 por ausência de data_emissao exigida pelo backend; criação API com data funcionou.
**Tratamento:** registrar e confirmar estado atual antes de atribuir correção ou nova falha. Não declarar CRUD completo com esse fluxo falhando. Correção específica não foi explicitamente incluída nos pedidos recentes.

## Ordem de execução proposta
1. Inventário completo dos contratos ativos e consumidores + baseline Docker.
2. Concluir alinhamento lateral/header e remover logo FA.
3. Traduzir API e frontend coordenadamente, com testes de contrato e autorização.
4. Implementar paginação banco/API/tabelas/combos sem alterar totais.
5. Otimizar gargalos comprovados e comparar medições.
6. Revisão independente, testes, build, atualização Docker e E2E.

## Validação e limites
- Aplicação exclusivamente pela stack Docker localhost:3000; não subir dev na 3001.
- Maven completo com saída/exit code reais, TypeScript separado do build, testes de contratos/paginação/segurança e Playwright desktop/mobile.
- Preservar dados demonstrativos, migrações e alterações de outros agentes; snapshots em .superpowers e backend/legacy não são código ativo a migrar indiscriminadamente.
- Não instalar dependências nem executar migração destrutiva sem autorização.
- Diretório não é repositório Git: nenhum commit/push previsto enquanto essa condição permanecer.

## Documentos relacionados
- docs/superpowers/specs/2026-11-11-contratos-portugues-design.md
- docs/superpowers/plans/2026-11-11-contratos-portugues.md
- docs/superpowers/plans/2026-11-11-preferencias-tema.md
