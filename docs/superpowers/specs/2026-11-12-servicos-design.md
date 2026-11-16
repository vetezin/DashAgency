# Serviços e composição de orçamentos

## Base aprovada na conversa

- Serviços podem ser cadastrados independentemente de orçamento.
- Cada orçamento novo reúne 1..N serviços; mesmo serviço pode participar de vários orçamentos.
- Associação chama-se `orcamento_servicos`, com `orcamento_id`, `servico_id` e demais atributos contratados.
- Manter `empresa_id` para proteção multiempresa no banco e aplicação.
- Usuário autorizou iniciar implementação em 12/11/2026.

## Abordagem

Catálogo e composição de orçamento na aplicação atual. Catálogo isolado foi considerado, mas não entrega relação solicitada. Receita direta por serviço foi descartada: cadastro não é cobrança. Reutilizar Spring/JPA, PostgreSQL e frontend Next/React existentes, sem dependências novas.

## Modelo proposto

`servicos`: id, empresa_id, nome varchar(150), descricao text opcional, preco_base numeric(12,2) >= 0, ativo boolean, criado_em, atualizado_em.

`orcamento_servicos`: id, empresa_id, orcamento_id, servico_id obrigatório, descricao varchar(200), quantidade numeric(12,3) > 0, valor_unitario numeric(12,2) >= 0, ordem integer >= 0, criado_em, atualizado_em.

FKs compostas asseguram mesma empresa para orçamento e serviço. Valores monetários dentro dos limites existentes de numeric(12,2). Quantidade com até 9 inteiros e 3 decimais. Item guarda cópia de descrição/preço; alterações no catálogo não recalculam histórico. Subtotal arredondado para 2 casas HALF_UP; total soma subtotais e permanece >= 0,01 e <= 9999999999,99. Empresa vem da autenticação.

## Contratos e comportamento

- Catálogo: listar paginado com busca/status, buscar, criar, atualizar e alterar atividade em `/api/servicos`.
- Sem exclusão física nesta primeira entrega; desativação preserva histórico.
- Contrato do orçamento acrescenta `servicos`, lista de objetos com servico_id, descricao, quantidade e valor_unitario. Ordem inferida da lista.
- Novos orçamentos exigem lista não vazia. Backend calcula total; não confia no valor_total informado.
- Serviço inativo não pode ser acrescentado. Histórico existente continua consultável.
- Nenhuma criação automática de receita/projeto, cobrança, recorrência ou mudança de assinatura.
- Proprietário/administrador editam; membro apenas consulta, conforme padrão atual.
- Operação orçamento+associações atômica, mantendo bloqueio de atualização já existente.

## Compatibilidade e decisões técnicas propostas

Orçamentos antigos não serão convertidos. Continuam consultáveis e com edição legada se ainda não tiverem associações; após receberem serviços, não voltam a ficar sem itens. Resposta expõe lista vazia nos legados. Atualização sem campo `servicos` preserva associações existentes e recalcula total a partir delas; lista explicitamente vazia é rejeitada quando orçamento já tem serviços. Isso evita remover composição por cliente antigo.

Ao editar composição existente, manter itens e preços sem alteração explícita, mesmo se serviço foi desativado; impedir introdução de novos itens com serviço inativo. Descrição/preço podem ser negociados. Nenhuma receita existente será recalculada por edição do orçamento, preservando comportamento atual; interface não deve sugerir sincronização automática.

Essas regras de compatibilidade são propostas técnicas, não decisões comerciais previamente aprovadas. Confirmar no aceite do plano.

## Interface

CRUD Serviços com identidade existente, filtros, paginação, modais 200 ms, skeleton, estados vazios/erro/retry e responsividade. Orçamento recebe linhas de serviço com quantidade, descrição e preço editáveis, subtotal e total. Seleção carrega todas as páginas disponíveis, sem truncamento silencioso. Edição busca detalhe atualizado antes de preencher composição.

## Segurança e testes

Testar referência cruzada entre empresas, escrita por membro, serviço inativo, precisão, limites, rollback, histórico após mudança do catálogo, preservação legada e regressões de receitas/orçamentos. Banco deve rejeitar associações cruzadas independentemente do backend. Não aplicar testes destrutivos no banco compartilhado.

## Fora do escopo

Administração global de assinaturas (prioridade seguinte), pagamentos, recorrência, descontos, tributação, exclusão de dados, vínculo direto novo entre orçamento e projeto/cliente.

## Ambiente

Sem Git no diretório atual; não inicializar, criar worktree ou alegar commit. Migrações atuais são scripts SQL versionados com histórico; não presumir Flyway. Validar frontend somente Docker localhost:3000 e backend localhost:8000; não iniciar porta 3001. Preservar volumes e dados existentes. Aplicação de migração exige inventário do destino e autorização específica antes de DDL, seguindo aviso dos scripts existentes.
