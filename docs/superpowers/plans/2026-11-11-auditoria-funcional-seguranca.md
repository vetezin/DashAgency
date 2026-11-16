# Auditoria funcional e segurança — Execution Plan

> **For agentic workers:** Use subagent-driven-development e dispatching-parallel-agents na execução. Checklist abaixo controla cobertura; não marcar aprovação sem evidência.

**Goal:** Validar todas as funcionalidades efetivamente disponíveis, incluindo interface, requisição, backend, persistência e autorização, sem confundir páginas demonstrativas com funcionalidades implementadas.
**Architecture:** Coordenador inventaria contratos e distribui frentes independentes. Subagentes usam contas/dados isolados e relatórios separados; navegador compartilhado tem um único dono por vez. Revisão final independente confere achados e lacunas.
**Tech Stack:** Next.js/React, Java/Spring Boot, PostgreSQL 16, Compose ahri-tech, Playwright e ferramentas existentes.
**Spec:** Pedido do usuário nesta conversa: vários subagentes testando segurança, formulários e chegadas ao backend; todas as funcionalidades disponíveis; primeiro apresentar plano. Execução depende de aprovação deste plano.

## Global Constraints
- Execução da auditoria aprovada pelo usuário após apresentação do plano. Não corrigir produto/dependências automaticamente.
- Usuário aprovou frontend e pediu dados de teste preservados para validação visual. Manter conjunto demonstrativo; exclusões apenas de fixtures descartáveis necessárias ao teste.
- Entrega final: tabela simples com nome da tela, funcionalidades testadas e situação real.
- Alvo exclusivo: stack local ahri-tech, portas 3000/8000/15433; confirmar identidade antes de mutações.
- Preservar dashboard_postgres_data e outros projetos. Nunca executar down -v, prune ou limpeza global.
- Usar empresas/usuários sintéticos dedicados por frente; não modificar conta ou registros do usuário.
- Exclusões somente de fixtures criadas pela auditoria, com IDs registrados. Se banco tiver dados não reconhecidos, não tocar neles.
- Sem força bruta, carga/DoS, exploração de RCE, exfiltração, chamadas a terceiros ou payloads destrutivos. Segurança ativa limitada a provas locais de baixo impacto.
- Não instalar dependências, mudar permissões, atualizar bibliotecas, aplicar migration ou corrigir produto sem autorização adicional. Testes e relatórios podem ser criados durante execução aprovada.
- Não registrar tokens, senhas reais, hashes de senha ou segredos. Evidências HTTP devem ser sanitizadas.
- Pasta sem Git: preservar originais se houver mudança autorizada; nenhum commit ou push simulados.
- Não prometer ausência absoluta de vulnerabilidades ou 100% de correção; declarar cobertura observada e limites.

## Review Focus
- Acesso cruzado entre empresas: leitura e escrita negadas, inclusive IDs em relacionamentos.
- Validação só no frontend: API deve rejeitar entradas inválidas sem gravar parcialmente.
- Valores financeiros/datas/status: formato, precisão e persistência coerentes, sem fabricar regras não especificadas.
- Erros de API: mensagem útil, formulário preservado e nenhum sucesso falso.
- Fluxos dependentes e exclusões: integridade referencial, confirmação e ausência de alterações em dados alheios.

## Entregáveis
Criar durante execução em `docs/validacao/2026-11-11/`:
- `inventario.md`: rotas, endpoints, ações, perfis e classificação de disponibilidade.
- `matriz.csv`: uma linha por cenário, com ID, módulo, ação, perfil/empresa, entrada, esperado, observado, resultado, evidência e achado associado.
- `seguranca.md`, `api-persistencia.md`, `formularios-e2e.md`, `runtime.md`: relatórios de cada frente.
- `achados.md`: defeitos reproduzíveis, severidade, impacto, passos, evidência sanitizada e correção sugerida.
- `resumo.md`: cobertura, contagens por resultado e decisão final.
- `evidencias/`: screenshots, logs sanitizados e resultados automatizados. Sem segredos.

## Fase 1 — Inventário e preparação (coordenador)
- [ ] Verificar instruções locais, eventual Spec Kit e testes existentes; usar artefatos existentes sem inicializar ferramentas.
- [ ] Confirmar Compose/health/versões e correspondência fontes/imagens, sem imprimir docker/.env.
- [ ] Inventariar todas as páginas, controles acionáveis, endpoints e aliases; mapear tela → método/rota → service → persistência. Usar CodeGraph e OpenAPI se disponível, conferindo código quando incompleto.
- [ ] Incluir autenticação/cadastro/logout, usuário atual, empresa/configurações, plano/assinatura e cada operação realmente exposta de clientes, projetos, categorias, receitas e despesas. Expandir se inventário encontrar outros módulos.
- [ ] Classificar dashboard/relatórios/serviços/orçamentos e controles de configurações como implementado, parcial ou indisponível conforme código real. Não excluir silenciosamente: registrar navegação e comunicação dos limites, sem exigir CRUD inexistente.
- [ ] Enumerar perfis realmente suportados; criar fixtures somente por fluxo suportado. Perfis sem provisionamento seguro ficam bloqueados, não receberão elevação via SQL improvisada.
- [ ] Registrar fixtures e ordem das dependências: empresas/contas → categorias/clientes → projetos → receitas/despesas, ajustando aos contratos encontrados.
- [ ] Definir resultados esperados pelo contrato/regra existente, não pelo retorno observado. Ambiguidades de produto viram pendências, não aprovação automática.

## Fase 2 — Quatro subagentes especializados
Após inventário, executar frentes em paralelo quando independentes. Cada agente escreve somente seu relatório, evidências e testes isolados. Nenhum edita código de produto.

### Agente A — Segurança e isolamento
- [ ] Revisar autenticação, senha/hash, JWT/expiração, logout e armazenamento, autorização no servidor, perfis e regras de empresa/assinatura.
- [ ] Testar sem token, token inválido/adulterado e expirado quando possível sem conhecer/alterar segredo; verificar 401/403 conforme contrato e ausência de dados vazados.
- [ ] Usar empresas A/B para testar acesso horizontal em listar/detalhar/criar/editar/excluir/status; tentar associar IDs estrangeiros em cliente/projeto/categoria. Confirmar que tentativas negadas não persistiram.
- [ ] Testar campos privilegiados extras (empresa_id, perfil, proprietário, IDs), sem assumir que todos existem: servidor deve ignorar/rejeitar ou aplicar regra autorizada.
- [ ] Revisar injeção SQL, XSS refletido/armazenado com marcadores inofensivos, CORS, relevância de CSRF, erros/stack traces e exposição de segredos. Não executar exploits de RCE.
- [ ] Reproduzir npm audit e revisar dependências Java com ferramentas já disponíveis; separar alerta de pacote, aplicabilidade ao projeto e exploração demonstrada. Registrar vulnerabilidades conhecidas, sem atualizações automáticas.

### Agente B — API, regras e persistência
- [ ] Cobrir todos os métodos/endpoints inventariados, incluindo aliases relevantes, consulta por ID, paginação/filtros quando existirem e IDs inexistentes.
- [ ] Exercitar operações positivas, duplicidades, tipos incorretos, JSON inválido, campos obrigatórios, limites de comprimento, enums inválidos, null/vazio e relações inexistentes/estrangeiras.
- [ ] Verificar valores monetários, datas e transições pelos contratos reais: zero/negativo, casas decimais, datas limite e combinações inválidas; não inventar restrições de negócio.
- [ ] Confirmar resposta/status, releitura pela API e persistência por SELECT restrito às fixtures, quando necessário; rollback/ausência de escrita em falhas.
- [ ] Cobrir integridade de exclusão e relacionamentos. Registrar concorrência/idempotência somente onde contrato justificar; sem carga.
- [ ] Executar suíte Maven existente; relatar executados, falhos e ignorados. Integrações ignoradas não contam como aprovadas; viabilizá-las apenas com configuração existente e banco isolado.

### Agente C — Formulários e E2E (dono exclusivo do Playwright)
- [ ] Para cada formulário real: criar, visualizar, editar, salvar/cancelar, status/excluir quando disponíveis; confirmar saída de rede e releitura, não apenas toast.
- [ ] Testar obrigatórios, limites, máscaras de documento/telefone/moeda, datas, selects, teclado, foco, validação inline, duplicidades e dados preservados após erro.
- [ ] Testar busca/filtros/paginação/ações por linha e estados vazio/carregando/erro, inclusive retorno 401/403/422/500 por simulação controlada no navegador se ferramenta permitir; distinguir mock de evidência real.
- [ ] Confirmar URL/método/payload/status das requisições e erros apresentados. Comparar payload com DTO/backend para detectar campos perdidos e sucesso falso.
- [ ] Validar desktop/mobile, menu/Escape/foco/resize, overflow e prefers-reduced-motion; registrar console e rede por fluxo.
- [ ] Revalidar falhas conhecidas: pattern do cadastro e script Vercel ausente; separar defeitos preexistentes de regressões.
- [ ] Testar logout e acesso subsequente a página protegida, incluindo histórico/reload; não assumir revogação de JWT se não houver esse contrato.

### Agente D — Runtime e contratos de entrega
- [ ] Conferir serviços, bind somente loopback, health, proxy frontend/backend e origem permitida; sem expor configuração sensível.
- [ ] Executar TypeScript e build com recursos existentes, coordenando uso de recursos para não competir com navegador ou alterar arquivos de build ativos. Build não substitui testes.
- [ ] Verificar volume isolado, histórico da V01 e ausência de executor automático por configuração/logs. Não reaplicar migration.
- [ ] Revisar documentação de execução e modos IntelliJ/dev/debug estaticamente. Restart, troca de modo e debug real somente em janela combinada com coordenador, após terminar E2E, sem parar outros projetos.

## Fase 3 — Consolidação e reprodução (coordenador + revisor independente)
- [ ] Cruzar matriz com inventário: cada ação disponível tem cenário positivo e negativo pertinente; endpoints sem interface também são cobertos.
- [ ] Reproduzir achados altos/críticos de forma segura e revisar falsos positivos; evidência insuficiente fica inconclusiva.
- [ ] Classificar: crítico/alto/médio/baixo, com impacto e condição de exploração. Parar frente afetada se houver risco de dados, fuga do alvo ou efeitos externos.
- [ ] Relacionar cada falha à camada: interface, contrato HTTP, autorização, service, persistência ou infraestrutura.
- [ ] Revisor independente confere evidências, regras esperadas e lacunas; não precisa repetir cegamente todos os testes.
- [ ] Apresentar backlog de correções priorizado. Sem corrigir automaticamente: usuário pediu validação e plano, não atualização de dependências ou implementação de módulos ausentes.

## Fase 4 — Reteste e entrega
- [ ] Se correções forem autorizadas: teste de regressão primeiro, menor mudança necessária, revisão e repetição do cenário e fluxos dependentes. Alterações relevantes exigem planejamento proporcional.
- [ ] Remover apenas fixtures próprias autorizadas ou deixar conta demonstrativa com relação explícita do que permaneceu. Não excluir registros do usuário.
- [ ] Confirmar serviços finais saudáveis e abrir resultado no navegador OpenCode.
- [ ] Entregar matriz completa e contagens aprovado/falhou/bloqueado/não aplicável; não há aprovação global enquanto cenário obrigatório estiver bloqueado ou falhando.

## Critérios de encerramento
- Todo item inventariado tem classificação e evidência rastreável; nada some por estar quebrado ou parcialmente implementado.
- Operações de negócio disponíveis verificadas da interface até API/persistência, quando houver interface; testes diretos cobrem endpoints restantes.
- Isolamento entre empresas e permissões demonstrados com testes negativos; bloqueios de perfis/expiração explicitados.
- Sem falhas críticas/altas abertas para recomendar produção. Se existirem, auditoria pode ser entregue, mas resultado será reprovado para produção.
- Falhas menores e recursos ausentes registrados com impacto; "stack rodando" não equivale a "todas funcionalidades aprovadas".

## Situação inicial conhecida (não substitui nova validação)
Cadastro/login e criar/listar/alterar status de cliente tiveram smoke test. Demais operações ainda não foram integralmente exercitadas. npm audit anterior: Next crítico; postcss/sharp/zod altos. Console anterior: script Vercel 404 e pattern do cadastro inválido. Dashboard sem resumo consolidado; serviços/orçamentos sem backend conhecido. Confirmar novamente no inventário.
