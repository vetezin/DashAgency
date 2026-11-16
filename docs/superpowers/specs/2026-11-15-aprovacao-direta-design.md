# Aprovação direta de orçamento

Design aprovado no chat; usuário autorizou implementação e publicação no Docker ativo.

## Objetivo
Simplificar cadastro e unir aprovação com criação do projeto, sem lançamento financeiro automático.

## Interface
- Remover Empresa; contexto vem da sessão.
- Cliente no topo, linha inteira. Data do orçamento substitui Emissão e inicia com data local de hoje, editável.
- Modal largo; serviços em uma linha com rolagem horizontal em telas pequenas. Apenas quantidade editável; descrição/preço preservados como snapshot do catálogo.
- Cadastro pendente; valor negociado aparece somente na revisão de aprovação.
- Aprovar abre revisão com cliente, serviços, total sugerido, valor final, nome/descrição do projeto. Confirmar abre segundo diálogo antes da mutação.
- Texto final: Após a aprovação, este orçamento não poderá mais ser editado. Um projeto será criado com as informações confirmadas e ficará disponível na aba “Projetos”.
- Ação Aprovar e criar projeto; sucesso Orçamento aprovado e projeto criado. Remover botão Converter em projeto; manter Ver projeto.

## Abordagem
Uma operação backend transacional aprova e cria projeto com snapshots. Duas chamadas frontend foram descartadas por poder deixar orçamento aprovado sem projeto. Reutilizar serviços/DTOs e componentes existentes; sem novas dependências ou migration se schema atual bastar. Preservar isolamento, locks, unicidade, financeiros e cancelamento. Orçamentos aprovados antigos sem projeto precisam continuar acessíveis à ação de gerar projeto pelo fluxo de revisão, sem desbloquear edição histórica.

## Fora do escopo
Editor de serviços no projeto, CRM, cobrança e alterações financeiras. Publicar no Docker ahri-tech existente, portas 3000/8000; não criar ambientes/portas alternativos.
