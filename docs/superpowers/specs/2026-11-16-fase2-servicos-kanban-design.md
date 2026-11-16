# Design Fase 2: Gestão de Serviços no Projeto e Kanban

## 1. Escopo
- Edição de serviços no projeto (adicionar/remover/alterar).
- Controle de andamento dos serviços (Status Kanban).
- Duas visões no projeto: Kanban (quadro) e Lista (tabela).
- Regras financeiras de recálculo sobre o valor negociado original.

## 2. Abordagem de Dados
- **Schema:**
    - `colunas_kanban`: (id, empresa_id, nome, ordem, essencial). 
        - 3 essenciais iniciais (Pendente, Em Andamento, Concluído).
    - `ProjetoServico` (update): ganha `coluna_id` FK (referenciando `colunas_kanban`) e `ordem_na_coluna` (integer).
- **Lógica de Recálculo:**
    - `ReceitaPrevista = ValorNegociadoOriginal + (SomaServicosAtuais - SomaServicosSnapshotOriginal)`.
- **Regra de Exclusão de Coluna:**
    - Somente colunas com `essencial = false` podem ser excluídas.
    - Ao excluir, todos os serviços (`ProjetoServico`) associados migram para a coluna `Pendente` (`essencial = true`, `ordem = 1`).

## 3. Endpoints/Contratos (Principais)
- `GET /api/empresas/{id}/colunas-kanban`
- `PATCH /api/projetos/{id}/servicos/{servico_id}` (update qtd/status)
- `POST /api/projetos/{id}/servicos` (add)
- `DELETE /api/projetos/{id}/servicos/{servico_id}` (remove)
- `PATCH /api/projetos/{id}/colunas-kanban/reordenar`

## 4. Limitações e Segurança
- Mínimo de 1 serviço no projeto sempre.
- Colunas essenciais imutáveis (nome/exclusão).
- Orçamento permanece imutável.
