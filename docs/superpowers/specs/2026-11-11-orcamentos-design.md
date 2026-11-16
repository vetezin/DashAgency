# Orçamentos — desenho para conclusão do MVP

## Estado
Implementação parcial em backend e frontend. Compilação Maven offline passou antes da reinicialização. Sem testes novos executados e sem migration aplicada. Não considerar módulo entregue.

## Objetivo e limites
Entregar CRUD real de orçamentos seguindo módulos existentes, preservando identidade visual, autenticação, contas demo, dependências e CORS. Sem Git. V01 intocada. Serviços e relatórios permanecem fora do escopo; percentual global de cobertura só será atualizado com evidências.

## Alternativas e decisão
- V02 completa: tabela orçamentos e vínculo opcional às receitas/parcelas existentes. Escolhida pelo usuário.
- V02 apenas orçamentos: menor alcance, mas não prova exclusão bloqueada por dependências reais.
- Pausar: descartada pelo usuário ao escolher V02 completa.

## Proposta técnica
- Empresa efetiva sempre obtida do usuário autenticado. empresaId informado deve corresponder à empresa autenticada; não concede acesso a terceiros. Formulário mostra apenas empresa autorizada, sem seletor global de empresas.
- Endpoints /api/orcamentos: POST, GET, GET /{id}, PUT /{id}, PATCH /{id}/status e DELETE /{id}. Escrita exige editor; leituras e alterações sempre limitadas à empresa autenticada.
- Descrição obrigatória (2–200 caracteres), valor positivo com no máximo duas casas decimais e dez dígitos inteiros (NUMERIC(12,2)), status rascunho/ativo/cancelado. Emissão obrigatória e validade opcional, ambas LocalDate; validade não anterior à emissão. Filtro inclusivo por período de emissão, status e descrição.
- Proposta de transições: rascunho permite ativo ou cancelado; ativo permite cancelado; cancelado terminal. Repetir status atual é permitido. Aplicar mesma regra em PUT e PATCH; retorno 409 para transição inválida.
- V02 aditiva e transacional: criar orcamentos; acrescentar orcamento_id opcional em receitas; FK composta por orçamento e empresa impede vínculo entre empresas. Sem cascade de exclusão. Registros existentes mantêm vínculo nulo. Sem tabela de faturas artificial.
- Reutilizar fluxo de receitas para aceitar vínculo opcional com orçamento da mesma empresa somente na criação; todas as parcelas criadas recebem vínculo. Edição preserva vínculo neste MVP; não permite adicionar, trocar ou remover orçamento.
- Exclusão com receita/parcela vinculada retorna 409. Integridade no banco cobre concorrência. Sem dependências, retorna 204.
- Frontend mantém componentes compartilhados, tabela e modais existentes. Máscara monetária reutilizada; filtros de status e período; empresa autorizada exibida no formulário. Navegação existente preservada.
- Validação de entrada segue convenção atual 422; conflito 409, não encontrado 404, sem autenticação 401 e sem permissão 403. Não alterar tratador global para forçar 400. Documentar diferença em relação ao pedido inicial.

## Banco e execução
Preparar V02 é autorizado. Aplicação no banco em execução exige confirmação específica após identificar banco/volume de teste. Não tocar volume antigo. Testes devem usar banco descartável ou transações isoladas sem remover dados existentes.

## Validação pendente
Testes de DTO, serviço, API e persistência; criação/listagem/edição/status/exclusão; filtros; isolamento entre empresas; permissões; vínculo real e DELETE 409. Maven, TypeScript/build e Playwright no proxy existente. Confirmar conta demo funcional. Atualizar relatório com resultados reais e limitações.

## Aprovação
Desenho aprovado pelo usuário em 2026-11-11: V02 completa, emissão obrigatória, validade opcional, transições descritas, vínculo definido somente na criação da receita e preservado na edição, validações 422 e conflito 409. Aplicação no banco em execução continua dependendo de confirmação específica.
