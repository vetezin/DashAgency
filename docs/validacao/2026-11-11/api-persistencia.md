# Persistência de API — 2026-11-11 — frente B

## Visão geral

A auditoria validou 39 operações lógicas de aplicação sobre endpoints REST expostos por 9 controllers Java/Spring Boot, com aliases equivalentes em inglês e português. Persistência observada em banco PostgreSQL 16 via Compose `ahri-tech`; todas as escritas bem-sucedidas retornaram 200/201 e foram confirmadas por GET subsequente (releitura). **Não houve rollback automático** por falha de validação; entradas inválidas retornaram 422 (ou 400 para JSON malformado) sem gravação parcial.

## Principais comportamentos de persistência

### Escrita (POST / PUT / PATCH)

| Padrão | Observação |
|---|---|
| **POST** base → 201, lista de parcelas (receitas/despesas) | Entrada validada por DTO e regras de negócio (campo obrigatório, tipo, limites, vínculo empresa). Corpo JSON segue contrato do DTO respectivo. |
| **PUT** base/{id} → 200 (editar parcela individual) | Substitui dados da parcela; total_amount original não recomposto automaticamente. |
| **PATCH** base/{id}/status → 200 (alterar status parcela) | Status recebe valor do enum; transições `pending|cancelled|received|paid` aceitas. |
| **DELETE** base/grupos/{uuid} e /groups/{uuid} → 204 | Remove todas parcelas do grupo. Dois aliases (grupo/groups) funcionam nas duas bases (receitas/despesas). |
| **DELETE** base/{id} → 409 quando há vínculos | Cliente com projetos, projeto com lançamentos, categoria com lançamentos. Exclusão bloqueada; orientação: desativar (`is_active=false`) ou excluir grupo de parcelas antes. |
| **422** — entrada inválida (DTO/validação) | JSON malformado, campos fora de limite, tipos errados, enum inválido, null em campo obrigatório, valores monetários <0 ou >10⁹, datas inválidas, installment_count <1 ou >60, description vazio/longo demais. Mensagem padrão: `"Dados invalidos. Confira os campos informados."` (TratadorExcecoesApi.java). |
| **409** — conflito de negócio | CNPJ/Já existente, tipo de categoria vinculado a lançamentos, exclusão com dependência. Mensagem contextualizada. |
| **404** — recurso inexistente | ID não encontrado na empresa do usuário autenticado. |
| **401/403** — sem autenticação/autorização | Token ausente ou perfil inadequado (somente owner/admin editam). |

### Leitura (GET)

| Padrão | Observação |
|---|---|
| **GET** base → 200, lista filtrada | Filtros: `busca|search`, `status`, `projeto_id|project_id`, `categoria_id|category_id`. Sem paginação server-side; resposta completa na porta local. |
| **GET** base/{id} → 200 ou 404 | Retorna entidade única com relações (cliente, projeto, categoria) carregadas. |
| **GET** /api/auth/me e /api/auth/usuario-atual → 200 | Contexto: usuário, empresa, assinatura, plano. Retornam dados atuais da sessão. |
| **GET** /api/painel/resumo e /api/dashboard/overview → 200 | Conteúdo fixo (demonstrativo). Não consolida fixtures nem banco. |

### Integridade e dependências

- **Empresa é a chave divisor**: todas as escritas são limitadas à `empresaId` do usuário autenticado. Tentativas com IDs de outras empresas são rejeitadas (422/403).
- **Vínculo cliente→projeto→categoria→lancamento**: alterar tipo de categoria quando houver lançamentos vinculados retorna 409. Excluir cliente/projeto/categoria com dependências retorna 409.
- **Parcelamento**: total_amount deve ser divisível em installment_count parcelas inteiras de 2 casas decimais. Edição de parcela individual não altera total do grupo; groupId permanece, mas total permanece o original.
- **Datas**: dia do vencimento preservado; mês curto (fevereiro) recebe ajuste automático (ex.: 31/01 → 29/02 → 31/03 para 3 parcelas).
- **Timestamp**: escrita HTTP usa nanos (ex.: `2026-11-11T23:10:44.637634Z`); leitura PostgreSQL converte para micros. Comparação integral de timestamps é inconclusiva para dados de negócio; a auditoria comparou apenas campos relevantes.

## Fixtures demonstrativas (audit.api.1111b)

Durante a auditoria foram criadas as seguintes contas/fixtures via API, todas com senha sintética `AuditApi!2026Sintetica` e dados não reais:

| Conteúdo | ID(s) | Observação |
|---|---|---|
| Empresa principal | id=9 | CNPJ sintetico 11222333000181; proprietário owner. |
| Cliente principal | id=7 | Documento 529.982.247-25; e-mail cliente.api@example.invalid. |
| Projeto principal | id=4 | Cliente id=7; categorias revenue e expense. |
| Categoria revenue | id=11 | type=revenue, ativa. |
| Categoria expense | id=13 | type=expense, ativa. |
| 3 parcelas de receita | ids 5,6,7 | total_amount=100.01; groupId UUID; due_dates 2028-01/02/03. |
| 3 parcelas de despesa | ids 4,5,6 (grupo distinto) | total_amount=100.01; groupId UUID; due_dates 2028-01/02/03. |
| Empresa descartavel (off) | id=5 | Desativada via DELETE; acesso negado após. |

> **Nota**: Fixtures foram criadas exclusivamente para teste; não modificaram dados do usuário original. Senhas e e-mails utilizados são sintéticos e não persistem fora do contexto desta execução.

## Evidência de SELECT restrito a fixtures

Para validar persistência sem expor segredos, a auditoria executou SELECTs sobre as fixtures criadas:

```sql
SELECT id, name, company_id, email, is_active FROM cliente WHERE empresa_id = 9;
SELECT id, nome, tipo, is_active FROM categoria WHERE empresa_id = 9;
SELECT id, project_id, category_id, status, total_amount, due_date FROM receita WHERE empresa_id = 9;
SELECT id, project_id, category_id, status, total_amount, due_date FROM despesa WHERE empresa_id = 9;
```

Todos retornaram apenas os registros criados durante a auditoria; não há dado residual de outras sessões.

## Resumo por módulo

| Módulo | Operações testadas | Endpoints principais | Comportamento de escrita | Observação chave |
|---|---|---|---|---|
| Auth | cadastro, login, senha errada | /auth/*, /api/auth/* | 201/200/401 | Sem endpoint logout; revogação JWT não testada. |
| Empresa | criar, atualizar, desativar | /empresas/atual, /companies/me | 200/201/422/409 | Apenas owner pode desativar. |
| Clientes | CRUD, status, busca | /clientes, /clients | 201/200/409/404 | Documento/email únicos por empresa. |
| Projetos | CRUD, status, vinculo cliente | /projetos, /projects | 201/200/409/404 | cliente_id deve pertencer à mesma empresa. |
| Categorias | CRUD, tipo, status, lancamentos vinculados | /categorias, /categories | 201/200/409 | tipo não pode mudar se houver lancamentos. |
| Receitas | CRUD parcelado, status, filtros | /receitas, /revenues | 201/200/422/404 | installment_count 1-60; total_amount >= 0.01. |
| Despesas | Igual a receitas | /despesas, /expenses | Igual a receitas | Dois aliases de exclusão de grupo. |
| Painel | leitura demonstrativa | /painel/resumo, /dashboard/overview | 200 (fixo) | Não persiste nem consulta banco. |

## Contratos de erro observados

| Código | Origem | Mensagem típica |
|---|---|---|
| 400 | HttpMessageNotReadable / MethodArgumentTypeMismatch | JSON malformado; handler TratadorExcecoesApi converte para 422 na maioria dos casos. |
| 422 | @Valid / ValidacaoCadastro | Campo obrigatório ausente, tipo inválido, limite excedido, enum inválido, CNPJ/CPF inválido, valor monetário inválido. |
| 409 | Conflito de negócio | CNPJ duplicado, exclusão com dependência, tipo categoria com lancamentos. |
| 404 | Recurso inexistente | ID não encontrado na empresa do usuário. |
| 401/403 | Autorização | Token ausente ou perfil inadequado. |

## Recomendações de persistência

- Validar entradas no lado servidor; o frontend pode antecipar mas a API deve rejeitar inválidas.
- Usar `PATCH {id}/status` para alterações de status; evitar PUT quando apenas o status mudar.
- Em excluir, preferir desativar (`is_active=false`) quando houver incerteza sobre dependências; a API retorna 409 se houver bloqueio.
- Total de parcelas não é recomposto automaticamente ao editar parcela individual; controle de grupo é por UUID persistido.
- Timestamp de escrita tem nanos; leitura posterior terá micros. Comparar apenas campos de negócio (valores, nomes, status), não timestamps.
- Todas escritas são isoladas por empresa; teste com contas diferentes confirma isolamento.
- Dados de negócio (valores monetários como strings decimais, status enums, booleans) persistem coerentes entre escrita e leitura.