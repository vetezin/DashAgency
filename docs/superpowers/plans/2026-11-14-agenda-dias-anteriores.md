# Agenda — dias anteriores

Design aprovado pelo usuário: dias anteriores a hoje esmaecidos, sem blur; continuam consultáveis. Novos compromissos em datas passadas bloqueados na interface e API. Edição e exclusão existentes preservadas. Hoje/futuro permitidos. Sem migration ou dependências novas; Docker existente porta 3000.

## Plano
- [x] Testar rejeição de criação passada, aceitação hoje/futuro e edição passada preservada no backend; implementar validação somente na criação.
- [x] Testar calendário passado consultável e sem criação, bloqueio de data passada no formulário; implementar estilo esmaecido e guardas frontend.
- [x] Executar suítes, TypeScript e reconstruir Docker. Playwright tentou acesso real; sessão anterior indisponível, redirecionou ao login. E2E autenticado pendente de login do usuário.
- [x] Atualizar regras de negócio e registrar evidências/limitações. Sem commit se Git indisponível.

## Evidências finais
Backend: 326 contabilizados, 309 executados, 17 ignorados, zero falhas/erros. Frontend: 99 aprovados; TypeScript aprovado. Builds Docker backend/frontend aprovados. Revisão frontend sem achados pendentes após corrigir atualização à meia-noite e contraste. Sem alteração de banco ou migrations. Sem Git. Lint não executado (ESLint ausente conforme diagnóstico anterior).

Data de referência: dia local do navegador na interface; API usa fuso da empresa quando cadastrado, com fallback explícito seguro. Validar compatibilidade com cadastro existente antes de implementar.
