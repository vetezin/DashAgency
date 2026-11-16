# Validação completa — acompanhamento

Escopo: abas restantes, frontend e cruzamento. Docker existente em 127.0.0.1:3000. Sem correção de código; preservar registros e configurações sensíveis.

Legenda: marcado significa etapa executada dentro dos limites descritos no relatório, não aprovação integral de todos os cenários possíveis.

- [x] Confirmar containers e listener Docker; baseline financeiro zero.
- [x] Clientes: listagem, obrigatoriedade, cadastro, edição e busca.
- [x] Categorias: cadastros receita/despesa, filtro de tipo e totais vinculados.
- [x] Projetos: vínculo cliente, cadastro, previstos, status inline e busca.
- [x] Serviços: edição Docker, precisão inválida, desativação, filtro e reativação E2E. Cadastro/obrigatoriedade completos não repetidos Docker; ver relatório inicial.
- [x] Orçamentos: composição vazia bloqueada, cálculo 2,5×150,50, persistência e receita vinculada.
- [x] Receitas: cadastro, edição de data, cancelamento/restauração, parcelamento, filtros e vínculos.
- [x] Despesas: cadastro, edição de data, parcelamento, filtros e vínculos.
- [x] Dashboard: SQL versus tela, período/fuso, cancelamento e parcelas futuras.
- [x] Relatórios: inspecionado; funcionalidade ausente, não aprovada.
- [x] Configurações: todas as abas inspecionadas, placeholders distinguidos; sem alterações sensíveis.
- [x] Superadmin: leitura Empresas/Assinaturas/Auditoria; defeito de modal confirmado. Usuário comum depende de credenciais autorizadas.
- [x] Frontend transversal: navegação desktop, console, menu e Dashboard mobile 390×844, paginação de página única.
- [x] Consolidar relatório: `relatorio-validacao-completa.md`.

## Cenários ainda não executados

- [ ] Edição completa de projeto e categoria; status de cliente/categoria.
- [ ] Mudanças Paga/Cancelada/Pendente de despesa e reflexos.
- [ ] CRUD destrutivo, conflitos de exclusão e duplicidade.
- [ ] Repetir no Docker composição com várias linhas/reordenação/remoção e todos os obrigatórios de Serviços.
- [ ] Adulteração de payload de orçamento para comprovar recálculo servidor.
- [ ] Todas as combinações de filtros, limites e datas inválidas.
- [ ] Paginação entre páginas com massa suficiente.
- [ ] Usuário comum/403 e isolamento entre empresas com credenciais autorizadas.
- [ ] Auditoria visual/responsiva completa de todas as tabelas/formulários/modais.
- [ ] Logout repetido Docker.

Não declarar aprovação global. Defeitos: modal administrativo fora da viewport e analytics 404. Relatórios e partes de Configurações ainda não implementados.
