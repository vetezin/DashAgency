# Agenda — regras de negócio

## Finalidade
Organizar compromissos da empresa em calendário mensal e visão diária. Cada mês mostra somente cards de 1 ao último dia, incluindo fevereiro em anos bissextos. A criação parte da visão do dia.

## Dados
- Título obrigatório, até 120 caracteres, sem título apenas com espaços.
- Data obrigatória, sem conversão de fuso: representa dia local do compromisso.
- Início e fim em campos separados, lado a lado no formulário.
- Dia inteiro dispensa horários; horários são armazenados como nulos.
- Tipo obrigatório: Geral, Reunião, Produção, Entrega, Atendimento ou Interno.
- Cliente opcional; projeto opcional, condicionado ao cliente.
- Observações opcionais, até 2.000 caracteres.
- ID, empresa e datas de auditoria controlados pelo servidor.

## Horários
Compromisso com horário exige início e término. Término deve ser posterior ao início no mesmo dia. Não há compromisso atravessando meia-noite nesta versão. Sobreposição é permitida. Novos compromissos somente hoje ou em datas futuras; criação em data anterior retorna HTTP 422. Compromissos antigos continuam consultáveis, editáveis e removíveis. No calendário, dias anteriores aparecem esmaecidos, sem blur, e não oferecem criação. Campo de data e envio do formulário também bloqueiam criação passada. Referência visual é dia local do navegador, atualizado à meia-noite e ao retornar à janela. API usa fuso horário cadastrado da empresa, com UTC quando ausente. Se navegador e empresa estiverem em fusos diferentes, API é autoridade final para criação.

## Cliente e projeto
Sem cliente, campo projeto permanece desabilitado. Selecionar cliente libera somente seus projetos. Trocar ou retirar cliente limpa projeto. Backend valida existência, empresa e vínculo independentemente da interface. Compromissos internos podem ficar sem ambos; cliente pode ficar sem projeto.

Se o cliente de um projeto for alterado no cadastro de projetos, compromissos vinculados acompanham o novo cliente automaticamente. Excluir projeto desvincula o projeto do compromisso, preservando compromisso e cliente. Excluir cliente, quando permitido pelas demais regras existentes, desvincula esse cliente dos compromissos; não apaga a agenda.

## Segurança e permissões
Sessão autenticada e contexto empresarial obrigatórios. Consultas e alterações restritas à empresa da sessão. Não se aceita empresa enviada pelo formulário como fonte de autorização. Proprietário e administrador podem criar, editar e excluir; membro consulta. Identificador de outra empresa não concede acesso.

## Persistência e exclusão
Criação e edição são persistidas no PostgreSQL. Exclusão exige confirmação na interface e remove compromisso; não existe lixeira nesta versão. Falha de gravação mantém formulário e informa erro. Calendário consulta intervalo inclusivo do mês, com estado de carregamento e possibilidade de tentar novamente.

## Tipos e evolução
Tipos são enum no backend, serializados como texto. Não existe cadastro, alteração de cor ou desativação pelo usuário. Novos tipos exigem mudança coordenada do código, interface e restrições do banco. Não se utiliza enum nativo PostgreSQL.

## Fora do escopo
Recorrência, lembretes, notificações, participantes, status de conclusão, bloqueio de sobreposição, sincronização com calendários externos e cadastro personalizado de tipos.

## Implantação e evidências
Implementado em 14/11/2026. Ambiente Docker `ahri-tech`, frontend http://localhost:3000/dashboard/agenda. Backend e frontend reconstruídos com sucesso. V06 cria `agenda_compromissos`; V07 ajusta propagação da troca de cliente do projeto. Ambas aplicadas com `ON_ERROR_STOP`, transação e registro no histórico. Migrations anteriores preservadas.

Backup pré-V06: `C:/Users/Victor/AppData/Local/Temp/opencode/agenda-before-v06.dump`. `pg_restore --list` validou leitura do arquivo; restauração completa não foi ensaiada.

Validação final:
- Backend: 320 testes contabilizados, 303 executados e 17 ignorados; zero falhas/erros. Integrações condicionais sem base descartável configurada permanecem ignoradas.
- Frontend: 95 testes aprovados; TypeScript sem erros.
- Build Docker backend/frontend aprovado.
- Playwright no Docker, sessão real sem mocks: projeto bloqueado sem cliente, filtragem e limpeza ao trocar cliente; criação; persistência após reload; edição; dia inteiro com horários nulos; exclusão com confirmação e persistência; fevereiro/2028 com 29 cards; viewport 390px sem transbordamento da página.
- API real rejeitou horário inválido com 422. Troca de cliente de projeto retornou 200 e propagou cliente ao compromisso no PostgreSQL.
- Revisão independente identificou regressão da FK ao trocar cliente; corrigida na V07 e reproduzida com sucesso na API real.

Dados de teste: empresas fictícias IDs 17, 18 e 19 criadas durante validação; assinaturas somente de 18 e 19 liberadas com autorização do usuário, validade de sete dias. Clientes/projetos de teste ficaram na empresa 19. Compromisso usado no E2E foi excluído pela interface. Nenhum dado de empresas preexistentes foi alterado.

Limitações: lint indisponível por ausência de ESLint instalado; não foram instaladas dependências. Inspeção visual por imagem não realizada; fluxo e responsividade estrutural verificados no navegador. Sem commit/push: diretório não possui Git.
