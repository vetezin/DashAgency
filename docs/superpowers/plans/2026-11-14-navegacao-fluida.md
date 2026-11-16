# Navegação fluida — plano de implementação

## Desenho aprovado na conversa

Objetivo: eliminar substituição do painel por validação de sessão a cada rota. Manter validação inicial, revalidação em foco e bloqueio imediato por evento de assinatura. API continua autoridade de autenticação/autorização. Sem novas animações, bibliotecas ou alteração de permissões.

Abordagem: remover validação bloqueante vinculada à rota; tratar 401 de chamadas autenticadas centralmente. Alternativa de manter consulta bloqueante por rota rejeitada por causar desmontagem; refatoração ampla do shell fica fora deste ajuste salvo regressão comprovada.

Inspeção: ConfiguracaoSeguranca aplica JWT, autenticacao e política de assinatura às rotas de negócio; administração exige concessão própria. Frontend já recebe ASSINATURA_BLOQUEADA por evento. Estado atual possui testes de guard executáveis com node:test e TypeScript.

## Tarefas

- [x] Atualizar teste de navegação: contexto já validado não deve ser requisitado nem desmontado por rota; acesso bloqueado continua impedido, incluindo saída de Configurações.
- [x] Adicionar testes de 401 central: somente chamada com token ainda atual dispara expiração; 403 comum/503 não encerram sessão.
- [x] Corrigir guard e apiRequest; preservar bloqueio de assinatura e revalidação em foco.
- [x] Rodar suíte frontend e TypeScript. Revisão independente dos arquivos alterados.
- [x] Reconstruir somente frontend Docker e validar navegação desktop/mobile, 401, 403, bloqueio de assinatura e indisponibilidade com respostas simuladas sem alterar banco.
- [x] Registrar evidências e limitações. Sem commit se raiz continuar sem Git.
