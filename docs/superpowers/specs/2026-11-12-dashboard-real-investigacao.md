# Dashboard com dados reais — investigação técnica

Data: 2026-11-12. **Investigação e proposta, não especificação aprovada nem autorização para implementar.**

## Escopo e método

CodeGraph consultado primeiro; evidências restritas a `backend/src` e `frontend` atuais. Resultados incidentais de snapshots retornados pelo índice foram desconsiderados. Inspeção estática, sem consultar banco, iniciar servidor, executar testes, instalar dependências ou alterar produção. Sem Git neste projeto. Único arquivo criado: este relatório. Trabalho paralelo de `page/size`, skeletons e modais permanece independente; não se deve consumir listagens paginadas para calcular o painel.

Brainstorming aplicado como investigação de opções, sem aprovação presumida. Ponytail: reutilizar módulo painel e biblioteca existente, sem nova infraestrutura.

## Conclusão principal

É viável mostrar **valores cadastrados agrupados pelo mês de vencimento**, com separação entre pendentes e recebidos/pagos. **Não é possível mostrar fluxo de caixa mensal efetivamente realizado com fidelidade**: não há data de recebimento ou pagamento efetivo, nem histórico de baixas. `criado_em` e `atualizado_em` não substituem essas datas.

“Dados reais” aqui significaria agregação dos registros persistidos da empresa; não comprovação de movimentação bancária, lucro contábil ou saldo de caixa. Não houve auditoria dos registros existentes ou das competências disponíveis no banco.

## Estado atual e fontes

- `frontend/app/dashboard/page.tsx`: página usa `DashboardLayout`, `StatCard`, `ContentCard`, `EmptyState`; quatro cards com `—` e “Resumo não conectado”. Movimentações ainda não conectadas; atalhos para receitas/despesas/clientes/projetos. Não apresenta valores demonstrativos como reais.
- `backend/src/main/java/com/agencia/financeiro/painel/controller/PainelController.java`: GET `/api/painel/resumo`, alias `/api/dashboard/overview`; sem filtro mensal atualmente.
- `backend/src/main/java/com/agencia/financeiro/painel/service/PainelService.java`: não lê repositórios nem empresa autenticada. Retorna constantes demonstrativas de maio/2026: receita 25000, despesa 8700, diferença 16300; compara receita com 21800 em abril. Clientes 12000/8000/5000; categorias 3500/2200/3000; projetos 6000/4500. **Nenhuma constante foi alterada.** Não basta conectar o frontend a esse endpoint para ter dados reais.
- `backend/src/main/java/com/agencia/financeiro/painel/dto/PainelResponse.java`: mês, totais de receitas/despesas, lucro/margem, receitas por cliente, despesas por categoria, lucros por projeto e comparação entre dois meses. Não possui série mensal. Campos monetários `BigDecimal`; contrato JSON explicitamente nomeado em português, com aliases. Não assumir que aliases de entrada alteram nomes de saída.
- `backend/src/main/java/com/agencia/financeiro/receita/model/Receita.java`: empresa, cliente, projeto, categoria, orçamento opcional, `valor`, `valorTotal`, `dataVencimento`, status, descrição, grupo/posição/quantidade de parcelas.
- `backend/src/main/java/com/agencia/financeiro/despesa/model/Despesa.java`: empresa, projeto, categoria e mesmos campos financeiros/parcelamento; sem cliente direto.
- `backend/src/main/java/com/agencia/financeiro/compartilhado/model/EntidadeBase.java`: apenas ID, `criadoEm`, `atualizadoEm` técnicos, em UTC. Qualquer alteração pode mudar `atualizadoEm`.
- `backend/src/main/resources/migration/V01_CRIA_ESTRUTURA_INICIAL.sql`: `receitas` e `despesas` usam `NUMERIC(12,2)`, valor positivo, `data_vencimento DATE NOT NULL`; índices separados por empresa e vencimento. V02 adiciona vínculo de orçamento à receita, não data de liquidação.
- `backend/src/main/java/com/agencia/financeiro/receita/dao/ReceitaRepository.java` e `despesa/dao/DespesaRepository.java`: consultas já seguem filtro por empresa e verificação das empresas de vínculos; há somas filtradas de `valor`, mas não série mensal por intervalo.

## Datas, parcelas e status: consequências

### Datas disponíveis

Data financeira de cada parcela: **vencimento**. Não há data de competência, emissão financeira, recebimento efetivo ou pagamento efetivo nos modelos inspecionados. Não inferir recebimento pelo orçamento, criação ou última edição.

`ReceitaService.alterarStatus` e `DespesaService.alterarStatus` apenas trocam status e salvam. Atualizações também permitem editar vencimento, valor, vínculos e status. Portanto, consulta de mês passado reflete **estado atual de parcelas daquele vencimento**, não fotografia histórica do fechamento. Cancelar ou editar hoje pode mudar o total de um mês antigo.

### Parcelas e dinheiro

`receita/service/ReceitaService.java` e `despesa/service/DespesaService.java`, métodos `criar`: uma linha por parcela; cada linha recebe `valor` individual e repete `valorTotal` original do grupo. Vencimentos calculados a partir da data inicial com `plusMonths(indice)`. Status escolhido na criação é copiado para todas as parcelas, inclusive futuras.

**Somar sempre `valor`, nunca `valorTotal`.** Exemplo existente em `backend/src/test/java/com/agencia/financeiro/compartilhado/service/ServicosFinanceirosTest.java`: 100.00 em 3 parcelas = 33.34 + 33.33 + 33.33. Somar `valorTotal` produziria 300.00 incorretamente. Não multiplicar pela quantidade nem juntar orçamento e receita para obter receita financeira. Após edição individual, o total original repetido pode não representar a soma atual do grupo.

`compartilhado/service/CalculadoraParcelamento.java`: divisão exata com centavos restantes nas primeiras parcelas; datas 31/jan, 28/fev, 31/mar no teste de 2026. Preservar essa lógica; agrupar cada parcela por seu vencimento persistido.

### Status reais

- Receita: enums `RECEBIDA`, `PENDENTE`, `CANCELADA`; persistidos como `recebida`, `pendente`, `cancelada`.
- Despesa: `PAGA`, `PENDENTE`, `CANCELADA`; persistidos como `paga`, `pendente`, `cancelada`.
- JSON atual em português (`recebido`, `pago`, `pendente`, `cancelado`), com aceitação de aliases ingleses. SQL usa valores persistidos, não rótulos do frontend.
- Sem status parcial, valor liquidado parcial, descontos, juros ou eventos de estorno. Não presumir suporte a pagamento parcial.
- Atraso não é status armazenado: derivar `status pendente AND data_vencimento < dataReferencia`. Vencimento hoje não está atrasado nessa definição.

## Indicadores viáveis e fórmulas honestas

Defina `M = [primeiro dia do mês, primeiro dia do mês seguinte)`, sempre dentro da empresa autenticada. Soma vazia = 0.00.

1. **Receitas previstas por vencimento**: soma de `receitas.valor` em M com status recebida ou pendente. Representa carteira cadastrada não cancelada, não receita contábil nem promessa garantida de entrada.
2. **Despesas previstas por vencimento**: soma de `despesas.valor` em M com status paga ou pendente. Inclui despesas já baixadas, evita confundir total previsto com apenas saldo pendente.
3. **Resultado previsto dos lançamentos**: receitas previstas menos despesas previstas do mesmo M. Pode ser negativo. Não chamar “lucro líquido”. Não inclui custos ausentes, tributos não lançados, saldos iniciais, depreciação ou competência contábil.
4. **A receber no mês**: soma de receitas pendentes cujo vencimento está em M. **A pagar no mês**: soma de despesas pendentes em M.
5. **Recebido/pago associado ao mês de vencimento**: soma em M com status recebida/paga. É viável, mas requer esse rótulo explícito. Parcela de janeiro recebida em março continua em janeiro nessa visualização; data efetiva é desconhecida.
6. **Recebimentos/pagamentos pendentes atrasados**: soma pendente com vencimento anterior à data de referência. Estoque na data atual, não série histórica de inadimplência. Indicar se cartão considera toda carteira ou somente M; preferir toda carteira com rótulo “até ontem”.
7. **Saldo previsto pendente do mês**: a receber menos a pagar. Não equivale a saldo de conta bancária; exclui baixados.
8. **Margem sobre lançamentos previstos**, opcional: `100 * resultado previsto / receitas previstas`, com arredondamento percentual definido no backend. Receita zero: `null`/“não aplicável”, não 0% inventado. Não chamar margem de lucro real.
9. **Comparação mensal**, opcional: diferença absoluta entre meses com mesma base/status; percentual `100 * (atual - anterior) / anterior` somente se anterior > 0. Anterior zero: percentual indisponível. Mês corrente incompleto deve ser identificado; não comparar acumulado parcial com mês inteiro sem aviso.
10. **Distribuições**, etapa posterior: receitas por cliente (`receitas.cliente_id`); despesas por categoria (`despesas.categoria_id`); resultado por projeto = receitas agregadas por projeto menos despesas agregadas separadamente pelo mesmo projeto. Sempre mesma janela e regra de status. Agrupar por ID, não só nome; incluir projetos com apenas despesas. Não chamar ranking de projetos de lucratividade contábil.

## Opções de produto, ainda não escolhidas

### A — Painel de vencimentos com dados persistidos (recomendação inicial)

Sem migração. Métricas 1–4 e gráfico mensal de receitas/despesas previstas, canceladas excluídas. Aviso permanente: “Valores por vencimento; não representam datas efetivas de caixa”. Entrega pequena e fiel ao modelo atual. Separação de baixados pode vir depois, com rótulos inequívocos.

### B — Painel focado em carteira pendente

Cards a receber/a pagar, atrasados e gráfico de vencimentos pendentes futuros. Muito útil para compromissos; não responde histórico de entradas/saídas. Exige decisão explícita se usuário procura planejamento ou resultado mensal da operação.

### C — Fluxo de caixa efetivamente realizado

Requer nova definição de produto e captura de data efetiva de recebimento/pagamento, validações de baixa/reabertura e estratégia para históricos sem data. Para baixas parciais, eventos/valores próprios seriam necessários; uma data na parcela não resolve parcelas parcialmente liquidadas. Nunca preencher histórico automaticamente com vencimento ou `atualizado_em`; preferir data desconhecida e indicador de cobertura. Maior escopo; não incluir na primeira entrega sem aprovação.

## Versão inicial proposta, não aprovada

- Seletor de mês, padrão mês atual na referência de calendário definida pelo produto.
- Cards: receitas previstas, despesas previstas, resultado previsto e a receber/a pagar (dois valores claramente rotulados no quarto bloco, ou cinco cards se design exigir).
- Um gráfico de barras agrupadas com receitas/despesas não canceladas por mês, janela curta de 6 meses terminando no mês selecionado. Série por vencimento; meses sem lançamentos devem aparecer como zero. Horizonte futuro é alternativa de produto, não requisito presumido.
- Sem ranking, pizza, novo motor analítico, caching, exportação ou alteração de lançamentos nesta etapa.
- Reutilizar layout/cards atuais. Estados loading, erro com retry e vazio devem seguir padrões existentes e trabalho paralelo; erro de API não vira zero silencioso. Não desenhar skeletons/modais nesta investigação.
- Reutilizar `frontend/lib/api.ts` (`apiRequest`) para autorização e tratamento de erro. Endpoint agregado independente de paginação, sem amarrar cálculo ao contrato das listagens (`page/size`).
- Avaliar evolução do `PainelResponse` e aliases com consumidores antes de renomear `lucro_total`/`margem_lucro`: semântica antiga é enganosa para a proposta. Série mensal e base temporal explícita precisam de contrato aprovado. Não assumir que o DTO atual já suporta gráfico.

## Gráficos e precisão monetária

`frontend/package.json` declara **recharts 2.15.0**. `frontend/components/ui/chart.tsx` já contém `ChartContainer`, tooltip e legenda sobre Recharts. Não é necessário instalar outra biblioteca. Declaração de dependência confirmada; não foi testada instalação física nem execução do componente.

Backend já mantém `BigDecimal`; `backend/src/main/java/com/agencia/financeiro/configuracao/ConfiguracaoJson.java` serializa `BigDecimal` como string decimal (`toPlainString`). Manter essa exatidão no contrato. Não agregar dinheiro via `number` JavaScript.

`frontend/lib/masks.ts:formatCurrency` converte string em `Number`; serve de alerta para totais agregados muito grandes. A proposta deve preservar string decimal exata nos cards, tooltips e tabela acessível, usando formatação decimal sem perda para o novo painel. Coordenadas numéricas aproximadas podem ser derivadas apenas na borda de apresentação do gráfico; nunca reaproveitá-las para somas/valores exibidos. Totais de muitas linhas podem ultrapassar limites do valor individual e precisão segura de centavos em JavaScript; não converter indiscriminadamente para centavos em `Number` sem limite demonstrado.

## Isolamento de empresa e autorização

`autenticacao/configuracao/ConfiguracaoSeguranca.java` protege rotas não públicas com autenticação. `painel` não é público. Entretanto, isso por si só não filtra dados.

Implementação futura deve obter `empresaId` exclusivamente de `UsuarioAutenticadoService.exigirUsuarioAtual()`, como serviços financeiros atuais. Nunca aceitar empresa livre por query/body ou confiar em filtro do cliente. Consulta de leitura não precisa de `exigirEditor` se produto mantiver mesma visibilidade das listagens; visibilidade de totais por perfil deve ser confirmada. Owner/admin editam; leitura atual usa usuário autenticado.

Todas as agregações e rankings precisam aplicar empresa no banco. Repetir proteção dos repositórios atuais quanto às empresas dos vínculos (cliente/projeto/categoria), inclusive em native SQL se adotado. Não filtrar dados históricos por categoria ativa ou projeto ativo sem requisito: inatividade de cadastro não cancela lançamento. Qualquer cache futuro teria de incluir empresa e filtros; desnecessário na primeira versão.

## Agregação no banco: desenho mínimo

Criar métodos de agregação próximos aos repositórios atuais e orquestrar em `PainelService` read-only. Não carregar entidades/listas completas, não usar fetch de cada página e não somar `valorTotal`.

Exemplo conceitual PostgreSQL para receitas (não executado; completar vínculos/empresa segundo padrão existente):

```sql
SELECT date_trunc('month', r.data_vencimento)::date AS mes,
       COALESCE(SUM(CASE WHEN r.status IN ('recebida', 'pendente')
                         THEN r.valor ELSE 0 END), 0) AS previsto,
       COALESCE(SUM(CASE WHEN r.status = 'pendente'
                         THEN r.valor ELSE 0 END), 0) AS pendente,
       COALESCE(SUM(CASE WHEN r.status = 'recebida'
                         THEN r.valor ELSE 0 END), 0) AS baixado
FROM receitas r
JOIN projetos p ON p.id = r.projeto_id AND p.empresa_id = :empresaId
JOIN clientes c ON c.id = r.cliente_id AND c.empresa_id = :empresaId
JOIN categorias cat ON cat.id = r.categoria_id AND cat.empresa_id = :empresaId
WHERE r.empresa_id = :empresaId
  AND r.data_vencimento >= :inicio
  AND r.data_vencimento < :fimExclusivo
GROUP BY date_trunc('month', r.data_vencimento)::date
ORDER BY mes;
```

Espelhar para despesas com `paga`, sem join de cliente direto. Duas consultas agregadas mensais bastam para cards e série da opção A; compor calendário de meses no serviço e preencher lacunas com zero. Filtro de intervalo diretamente na coluna preserva possibilidade de uso de índice; não aplicar `date_trunc` no WHERE.

Nunca juntar receitas e despesas cruas por projeto antes de somar: relação N×M multiplica valores. Para resultado por projeto, agregar separadamente e combinar por ID. Validar mês e limitar janela no backend. Índice composto `(empresa_id, data_vencimento)` pode ser avaliado depois com volume/plano real; não criar por suposição. Índices atuais são separados. Snapshot transacional consistente entre consultas pode ser avaliado conforme exigência de consistência sob alterações simultâneas; read-only isoladamente não garante mesma fotografia em READ COMMITTED.

## Testes necessários quando houver implementação aprovada

1. Unitários de serviço: empresa obtida do principal; vazio; canceladas excluídas; estados corretos; diferença negativa; percentual sem divisão por zero; nenhuma soma com `valorTotal`.
2. Integração de repositório em banco compatível com PostgreSQL: limites de mês semiabertos, dezembro/janeiro, fevereiro bissexto, parcela 31/jan, meses sem dados, todas canceladas, precisão dos centavos e totais grandes. Evitar considerar mock de repositório como prova do SQL.
3. Segurança: duas empresas com datas/nomes iguais; nenhuma mistura nos totais/séries/rankings; vínculos de outra empresa; token ausente/inválido; perfil leitor conforme política aprovada. Testar ambos aliases do endpoint se mantidos.
4. Contrato HTTP: nomes de campos, strings decimais, intervalo ordenado, filtro de mês inválido/fora do limite, null para percentual indisponível; não regredir contrato após trabalho paralelo.
5. Regressão financeira: 100.00/3 continua 33.34+33.33+33.33; editar/cancelar muda estado atual da coorte de vencimento; não inventar data efetiva; não somar orçamento convertido junto com receita.
6. Frontend/E2E com Playwright após autorização: trocar mês, zero vs vazio vs erro, loading/retry, resposta tardia de seleção anterior, leitura móvel, teclado, legenda/texto alternativo ou tabela equivalente, tooltip monetário exato, console sem erros e nenhum dado da empresa anterior após troca/logout.
7. Build/typecheck/lint conforme scripts reais; nenhuma dessas verificações foi executada nesta investigação.

Base útil existente: `backend/src/test/java/com/agencia/financeiro/compartilhado/service/ServicosFinanceirosTest.java` já cobre divisão exata, calendário, vínculos de empresa e permissão de escrita. Não há evidência suficiente nesta inspeção para afirmar cobertura atual do painel.

## Decisões necessárias do usuário

1. Objetivo principal: acompanhar carteira/vencimentos cadastrados ou caixa efetivamente recebido/pago? Decide entre A/B e nova modelagem C.
2. Confirmar exclusão de canceladas e se cards mensais mostram total não cancelado, apenas pendentes, ou ambos separados.
3. Confirmar nomes honestos: “resultado previsto” em vez de “lucro líquido”; aceitar aviso de base por vencimento.
4. Janela desejada: histórico de 6/12 meses, próximos meses ou combinação; mês corrente parcial e referência de calendário/fuso para hoje.
5. Acesso: todos usuários autenticados da empresa podem ver totais/rankings ou há restrição por perfil?
6. Caso queira caixa real: como obter datas antigas desconhecidas e se existem liquidações parciais, juros ou descontos que devem entrar no produto.

**Próximo passo: decisão de produto e aprovação de desenho. Não iniciar implementação a partir deste relatório.**
