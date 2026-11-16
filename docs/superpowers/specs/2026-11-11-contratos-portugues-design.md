# Contratos em português, paginação e carregamento

## Escopo aprovado na conversa
Padronizar API e interface em português: rotas, parâmetros, campos de entrada/saída, valores de status e mensagens. Adaptar frontend e backend juntos. Listagens paginadas no banco. Investigar lentidão pela stack Docker e concluir correção do espaço entre lateral e conteúdo.

## Ajuste adicional solicitado
- Remover logo/bloco com letras FA do canto superior esquerdo da lateral, tanto expandida quanto recolhida e no mobile. Preservar identificação do usuário/empresa, controle de tema e botões de navegação.

## Decisões técnicas propostas
- Campos JSON em português snake_case, sem acentos: empresa_id, nome, telefone, ativo, criado_em, atualizado_em. Termos convencionais como id, email e status permanecem.
- Contratos HTTP padronizados; não renomear indiscriminadamente APIs de bibliotecas, palavras da linguagem, métodos HTTP ou estrutura física do banco.
- Rotas portuguesas canônicas. Entradas inglesas já suportadas podem permanecer como aliases de compatibilidade; respostas não duplicam campos ingleses.
- Valores de domínio em português na API. Converter na fronteira quando armazenamento legado exigir; preservar registros, autorização e isolamento por empresa. Perfis de autorização não podem ser traduzidos por substituição textual cega.
- Listagens: pagina (base 1), tamanho (20 padrão, máximo 100), busca e filtros portugueses. Resposta: itens, pagina, tamanho, total_itens, total_paginas. Ordenação estável com desempate por id. Filtros aplicados antes da paginação.
- Combos de formulários devem continuar encontrando registros além da primeira página; usar busca paginada ou carregamento completo controlado, conforme consumidor existente.
- Somatórios financeiros e indicadores usam conjunto filtrado completo, nunca somente página atual.
- Medir chamadas, tempo e volume antes/depois. Não prometer ganho sem evidência. Evitar novas dependências.

## Alternativas
1. Traduzir só mensagens: menor custo, rejeitada porque usuário pediu também respostas JSON.
2. Tradução coordenada e paginação real: escolhida na conversa; altera consumidores junto ao contrato.
3. Renomear banco e toda implementação interna: risco sem benefício ao contrato; fora do escopo.

## Validação e restrições
Somente aplicação Docker localhost:3000; não abrir servidor 3001. Preservar dados demonstrativos, migrações e alterações de outros agentes. Testes de serialização, paginação, filtros, isolamento e autorização; TypeScript, Maven, build Docker e fluxos Playwright. Sem push. Sem commit enquanto pasta não for repositório Git.

## Situação do layout
Correção implantada e validada no Docker: sidebar.tsx participa do flex no desktop (sticky/shrink-0), reserva fixa lg:pl-72 removida de layout.tsx, bloco FA removido. Header/lateral coincidem em 240px/72px; mobile overlay sem overflow. Evidências: docs/superpowers/specs/2026-11-11-baseline-carregamento.md. Contratos e paginação ainda em implementação; não confundir implantação do layout com entrega integral.
