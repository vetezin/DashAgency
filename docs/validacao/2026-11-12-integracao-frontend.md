# Integração local — Serviços e administração

Data: 12/11/2026. Aplicação principal: http://localhost:3000. Backend: http://localhost:8000.

## Implementação e revisão

- Guard usa UsuarioContexto compartilhado; páginas de negócio só montam após contexto válido e assinatura com acesso ativo. Configurações permanece disponível sem assinatura ativa.
- Revalida navegação, foco e evento ASSINATURA_BLOQUEADA. Respostas ultrapassadas ignoradas. 401 oculta filhos e encerra sessão; indisponibilidade conserva token e oferece retry.
- Foco consulta em segundo plano para conservar formulário; carga/navegação/retry/evento de bloqueio não montam negócio enquanto pendentes. Negativa ou erro efetivo ocultam conteúdo.
- Revisão independente inicial apontou perda de estado por desmontagem ao foco. Teste novo falhou antes da correção (1 falha/5), passou após. Re-review: P1 resolvido, nenhum novo achado concreto. Relatório: `.superpowers/sdd/2026-11-12-superadmin/integracao-review.md`.
- T4 fix1: P1/P2 ADDRESSED. T5 fix2: nenhum achado; P2 ADDRESSED. Isso não substitui integração administrativa real.

## Verificação executada

- `node --test tests/*.test.cjs`: 80 testes, 80 aprovados, 0 falhas/skips.
- `npx tsc --noEmit`: exit 0, executado separadamente porque Docker build ignora tipos.
- Docker build frontend: exit 0; Next.js 16.2.6, 21 páginas geradas.
- `docker compose --env-file docker/.env -f docker/compose.yml -f docker/compose.teste.yml up -d --no-deps frontend`: container recriado com nova imagem, sem recriar banco/backend.
- `docker ps`: frontend 3000, backend 8000, PostgreSQL 15433; banco healthy.
- `docker inspect ahri-tech-db-1`: volume efetivo `dashboard_postgres_teste_data`.

## Playwright autenticado no Docker principal

Sem gravar dados de demonstração, alterar assinatura ou conceder privilégios:

1. Login normal: dashboard aberto e resumo financeiro real carregado.
2. Navegação por links: Serviços, Orçamentos, Configurações abriram com contexto autenticado.
3. Serviços: catálogo vazio; modal abriu, submit sem nome bloqueado por required; cancelamento fechou modal.
4. Orçamentos: modal abriu; catálogo sem ativos desabilitou seleção/inclusão e informou exigência de ao menos um serviço; cancelamento fechou modal. Persistência composta não testada no navegador principal sem fixtures.
5. Configurações: seção administrativa ausente para conta comum, dados da empresa disponíveis. Nenhum privilégio concedido para facilitar teste.
6. Após rebuild final, campo Nome da empresa recebeu rascunho NÃO salvo. Evento focus disparado; após 1,2 s: mesmo nó DOM=true, rascunho preservado=true, conectado=true, token presente=true. Nenhum submit.
7. Console: um 404 de `/_vercel/insights/script.js`, sem outro erro observado nos fluxos percorridos. Problema de analytics fora do escopo; não é prova de console inteiramente limpo.

## Evidências anteriores preservadas e limites

Suíte backend anterior contra PostgreSQL descartável: 301 testes, 0 falhas/erros/skips, BUILD SUCCESS (PowerShell reportou exit 1 por stderr). HTTP temporário validou bloqueio/contexto, ativação de negócio e orçamento de dois itens com total 250.99; requisição de orçamento alheio falhou no script e não prova esse endpoint. Não repetidos nesta rodada frontend.

Ainda não comprovados: fluxo administrativo autenticado no navegador, comandos/409/revogação HTTP reais, concorrência de transações administrativas e rollback físico Java da auditoria; não inferir isso das suítes verdes. Testes frontend comportamentais usam VM, exceto verificações Playwright acima. Sem teste de suspensão real no banco principal para evitar alteração de assinatura.

Conta dedicada, MFA e provisionamento real dependem de confirmação específica. Produção não liberada. Sem commit/push: diretório não é repositório Git. Nenhuma dependência instalada, migração reaplicada ou volume removido.
