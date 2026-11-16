# Superadmin — administração da plataforma

**Status: início da implementação isolada autorizado em 12/11/2026; três decisões abaixo aprovadas pelo usuário. Integração, testes compartilhados, DDL e provisionamento permanecem sujeitos aos gates específicos.**

Aprovação registrada nesta execução, sem ampliar seu alcance:
1. Conta dedicada, concessão por procedimento controlado; MFA obrigatório antes de produção; nenhum administrador promovido automaticamente. Conta/tenant exatos não foram escolhidos aqui.
2. Novas ativações exigem vencimento; limite UTC exclusivo (`agora >= expira_em` bloqueia); nulos legados preservados explicitamente. Nenhum período comercial automático aprovado.
3. Assinatura inválida bloqueia todo negócio, inclusive GET. Contexto/situação/preferências próprias permanecem disponíveis; administração por capacidade independente da assinatura, sem bypass financeiro.

Demais detalhes técnicos descritos como propostas não se tornam decisões humanas aprovadas por este registro. Operação real, retenção/acesso da auditoria e MFA real continuam gates de segurança.
Data: 12/11/2026. Investigação: `.superpowers/sdd/2026-11-12-superadmin/investigacao.md`.

## Intenção e decisões já aprovadas

Administrar assinaturas pela aplicação, eliminando SQL operacional rotineiro. Mesmo login e mesma aplicação. Em Configurações, seção **Administração da plataforma**, exclusiva de superadmin, com Empresas / Assinaturas / Auditoria. Permissão global separada de proprietário/administrador/membro; autorização backend em cada endpoint; nenhum acesso financeiro automático entre tenants.

Ativação, suspensão, reativação e alteração de validade exigem motivo, confirmação e auditoria transacional. Bloqueio efetivo no backend. Sem pagamento, troca de plano, impersonação, exclusão de empresas ou promoção implícita de qualquer conta. A autorização para investigar em paralelo não autoriza provisão, DDL ou mudanças na autenticação em produção.

## Abordagens e recomendação técnica

Navegação/aplicação já decididas; não reabrir painel separado. Para identidade global:

1. **Tabela de concessão vinculada ao usuário existente — recomendada.** Preserva login, empresa obrigatória e perfis atuais. Consulta da concessão viva por requisição garante revogação sem esperar JWT expirar. Mais uma relação pequena e auditável.
2. Booleano global em usuarios: menor esquema, porém mistura cadastro/perfil comum com poder global e dificulta histórico de concessão. Viável, menos seguro contra mass assignment.
3. Identidade administrativa sem empresa: separação conceitual maior, mas exige alterar principal, emissão JWT, guard e contratos que hoje exigem empresa. Fora do menor recorte.

Recomendação é proposta, não escolha humana confirmada. Não adicionar SUPERADMIN a PerfilUsuario nem derivar privilégio de login `admin`, email, plano ou propriedade da empresa.

## Identidade e concessão/revogação

Propor `concessoes_plataforma` com usuário único FK restritiva, `ativa` default false, versão, criado/atualizado em UTC. Uma capacidade fixa SUPERADMIN, sem hierarquia/perfis configuráveis. Usuário novo não recebe linha nem privilégio. Nenhum DTO de cadastro, empresa ou preferência aceita campos globais.

Procedimento operacional controlado fora da API pública, autenticação operacional restrita, ambiente e usuário alvo identificados por ID, motivo obrigatório, conferência independente e transação única para concessão/revogação + auditoria. Não fornecer seed/default, senha padrão, autoelevação, seleção automática do primeiro proprietário ou endpoint web de concessão nesta entrega. Primeiro provisionamento tem ator operacional identificável, sem inventar usuário autenticado para preencher auditoria. Revogar a última concessão exige procedimento de recuperação documentado; não criar bypass secreto para evitar lockout.

Permissão consultada no banco em cada endpoint administrativo, inclusive leitura. Authority `PLATAFORMA_SUPERADMIN` pode representar resultado corrente, nunca claim autoritativa persistente. Serviço próprio `AutorizacaoPlataformaService.exigirSuperadmin()` devolve ator validado; método de mutação revalida concessão dentro da transação e serializa com revogação usando a mesma ordem de locks. Revisar deadlocks e self-target antes da execução.

JWT continua identificando usuário/empresa. Não é necessário incluir privilégio no token. Contexto adiciona `permissoes_plataforma: ["superadmin"]` ou `[]`; perfil atual não muda. Sessões abertas: próxima requisição administrativa após commit da revogação é negada mesmo com JWT válido. Requisição já autorizada pode concluir; operações em andamento não são desfeitas. Usuário desativado continua recebendo 401 pelo conversor atual. Suspensão da assinatura não desativa usuário nem empresa e não bloqueia administração global válida; não libera seu negócio.

Conta operacional dedicada é recomendação de segurança dentro do modelo atual; quem é essa conta e seu tenant são decisões humanas. Empresa desativada hoje desativa usuários, podendo indisponibilizar administrador vinculado; documentar dependência antes de provisionar.

## Modelo proposto — nenhuma migração criada

Reservar apenas intenção **V05_ADMINISTRACAO_PLATAFORMA.sql**, depois de V04 de Serviços integrada; nome/versão reconfirmados no gate serial. SQL assistido com histórico próprio, nunca no startup. Não alterar V01 nem SQL legado.

- `concessoes_plataforma`: id, usuario_id UNIQUE NOT NULL FK usuarios RESTRICT, ativa NOT NULL default false, versao BIGINT NOT NULL, criado_em, atualizado_em TIMESTAMPTZ. Não inserir concessão na migração.
- `assinaturas`: adicionar `versao` BIGINT NOT NULL default 0 para controle otimista; ampliar CHECK de status para `suspensa`; preservar plano/empresa/datas existentes. Enum Java SUSPENSA e externo `suspenso`, coerente com externo `ativo` já existente. Validade efetiva derivada, sem job que altere status para expirada automaticamente.
- `auditoria_plataforma`: id, ator_usuario_id nullable FK RESTRICT, ator_operacional nullable identificador controlado, empresa_id nullable FK RESTRICT, assinatura_id nullable FK RESTRICT, usuario_alvo_id nullable FK RESTRICT, acao, motivo limitado, ocorrido_em TIMESTAMPTZ, antes/depois JSONB com lista explícita de campos, versao_anterior/posterior quando houver. CHECK exige exatamente um tipo de ator; alvo obrigatório compatível com ação. Concessão/revogação usa usuario_alvo_id; gestão de assinatura usa empresa/assinatura coerentes. Índices por empresa+instante+id e ator+instante+id.

Não usar serialização de entidades em JSONB; registrar somente IDs, status, início, vencimento, versão e mudança de concessão. Sem hash, token, senha, saldo, clientes ou conteúdo financeiro. Auditoria sem UPDATE/DELETE em controllers/repositories usuais; separar permissões do usuário DB antes de produção quando disponível. Append-only da aplicação não é garantia contra dono do banco. Retenção/acesso/backup exigem política operacional antes de produção; não implementar limpeza automática.

## Gestão e invariantes

Consulta global retorna empresa id/nome/status e assinatura id/plano/status/início/validade/acesso efetivo/versão. Não retorna contato pessoal por padrão nem agrega finanças. Paginação `page`/`size`, página inicial 1, ordenação determinística por id; propor size padrão 20 e limite 100. Busca nome e filtros enumerados; consultas parametrizadas.

Transições propostas:

- Ativar: PENDENTE para ATIVA; definir início pelo relógio servidor se ausente; validade explicitamente escolhida conforme decisão 2.
- Suspender: ATIVA para SUSPENSA; preservar início/validade/plano/empresa. Pode suspender registro ATIVA cujo vencimento já passou, sem conceder acesso.
- Reativar: SUSPENSA ou EXPIRADA para ATIVA; exigir validade futura ou concessão sem prazo explicitamente permitida. Não ressuscitar CANCELADA/AVALIACAO nesta entrega. **[Decisão T3 — 12/11/2026] Vencimento futuro obrigatório; a "concessão sem prazo" não é criada nesta política. `expira_em` nulo legado é preservado até alteração explícita.**
- Alterar validade: PENDENTE/ATIVA/SUSPENSA/EXPIRADA; não alterar status implicitamente. Prorrogar ATIVA vencida pode restaurar acesso por regra temporal: confirmação deve dizer isso. EXPIRADA permanece bloqueada até reativação explícita.
- Repetição sem mudança e transição incompatível: 409, sem novo evento de sucesso. Payload inválido/motivo vazio/data inválida: 422. Versão divergente: 409, recarregar antes de nova confirmação.

Cada mutação bloqueia/carrega alvo, confere versão, valida identidade/capacidade/transição, aplica e grava auditoria na **mesma transação**. Falha de auditoria aborta alteração. Horário UTC e Clock injetável. Sem alteração de plano, status da empresa ou perfis como efeito colateral. Campo expira_em nunca vira null por omissão. Antes da execução definir a semântica de início futuro e instante exato de expiração; recomendação na decisão 2.

## Contratos propostos

Base nova `/api/administracao`, sem aliases em inglês novos.

- GET `/empresas?page=1&size=20&busca=...&status_empresa=...&status_assinatura=...`: `{itens,page,size,total_itens,total_paginas}` com projeções mínimas.
- GET `/empresas/{empresaId}`: empresa mínima, assinatura atual e acesso efetivo; histórico consultado pela rota de auditoria, não lista ilimitada embutida.
- GET `/assinaturas?page=1&size=20&empresa_id=...&status=...`: mesma paginação.
- GET `/assinaturas/{assinaturaId}`: detalhe mínimo + versão. Empresa do alvo vem do banco; não aceitar par empresa/assinatura contraditório do cliente.
- POST `/assinaturas/{id}/ativar`, `/suspender`, `/reativar`, `/validade`: comandos distintos, corpo `motivo`, `versao`; comandos com validade recebem `expira_em` explícito ou `sem_validade: true` conforme política aprovada. Suspender não recebe campos de validade. Validade explícita null sem permissão/política é 422. Retorno 200 com assinatura atualizada, nova versão e `auditoria_id`. **[Decisão T3 — 12/11/2026] `sem_validade` não existe no contrato implementado: `expira_em` explícito e obrigatório em `ativar`/`reativar`/`validade`; omissão, `null` ou valor não futuro resultam em 422. `suspender` recebe apenas `motivo` e `versao`.**
- GET `/auditoria?page=1&size=20&empresa_id=...&ator_usuario_id=...&acao=...&inicio=...&fim=...`: paginação e filtros validados, ordem ocorrido_em desc/id desc. Sem mutação/exclusão.

Envelope conserva `detalhe` e adiciona `codigo` para casos tipados. 401 sessão inválida; 403 `PERMISSAO_PLATAFORMA_NEGADA`; 403 `ASSINATURA_BLOQUEADA` com motivo enumerado mínimo (ausente, pendente, suspensa, vencida, cancelada, empresa_inativa); 404 alvo ausente somente depois de autorizar; 409 conflito; 422 entrada inválida. Não usar 401 para assinatura bloqueada. Não expor existência de empresas a usuário sem capacidade global.

## Autorização e isolamento de rotas

Ordem da política: públicas explícitas; contexto/próprio estado autenticados; administrativas autenticadas + concessão global; negócio autenticado + acesso efetivo + regras de perfil/tenant atuais; não classificadas negadas. Usar AuthorizationManager central na cadeia atual e autorização no serviço administrativo; não espalhar cópia da regra de assinatura em todos os módulos. Manter autenticação JWT antes da política, sem exigir assinatura dentro do conversor, pois isso impediria contexto/admin.

Manter aliases atuais sob política idêntica. Rotas exatas no relatório de investigação. Nenhum bypass global nas famílias clientes/projetos/categorias/receitas/despesas/orçamentos/serviços/painel/empresa atual. `empresaId` do negócio permanece o do principal; não aceitar header/query de tenant por ser superadmin. Não reutilizar EmpresaService.desativar como suspensão.

Exceções propostas durante bloqueio: contexto/estado próprio e preferências próprias; qualquer leitura adicional de negócio depende decisão 3. Login/cadastro/saúde continuam política pública existente. Documentação pública já existente é preservada; revisar exposição operacional antes de produção sem ampliar esta entrega. Não liberar `/api/**` por método GET.

Acesso reavaliado a cada requisição, sem cache positivo entre requisições: efeito da suspensão/vencimento inclusive em sessões antigas na próxima chamada. Respostas já entregues e requisições em curso não são apagadas. Não prometer logout remoto completo; JWT válido sem concessão ainda pode autenticar no próprio contexto. Falha de banco na autorização nunca libera operação; responder indisponibilidade, não falso 401.

## Interface e reutilização

Configurações preserva Empresa/Usuário/Notificações/Segurança/Integrações. Adiciona seção condicional `Administração da plataforma`, com subseções locais Empresas, Assinaturas, Auditoria; não criar nova aplicação ou alterar sidebar de Serviços. Esboço:

```text
Configurações
  Empresa / Usuário / ...
  Administração da plataforma [somente capacidade global]
    Empresas | Assinaturas | Auditoria
    Busca + filtros + tabela paginada
    Detalhe selecionado: situação, plano, validade, histórico
    Ação: resumo antes/depois, motivo, confirmação
```

Reutilizar ContentCard, DataTable, Button, Input/Select/Textarea, LoadingState, InfoRow/TimelineItem. Componentes administrativos separados do formulário da própria empresa. Navegação por teclado, labels, foco na confirmação/erro, feedback anunciado e botões ocupados/desabilitados; confirmar nome da empresa e efeito antes de enviar. Conflito recarrega detalhe sem repetir comando automaticamente.

Guard usa contexto backend, nunca auth_user como autoridade. Permitir shell de contexto/regularização e Configurações/admin a operador global válido sem exigir assinatura do tenant. Para usuário bloqueado, mostrar situação sem disparar consultas financeiras. Tratar 403 de assinatura centralmente no cliente; reconsultar contexto e apresentar estado, não limpar sessão como se expirasse. Após revogação, próxima API 403 remove área e contexto é renovado. Revalidar ao foco/navegação administrativa; nenhuma promessa de atualização instantânea sem requisição. Evitar que layout carregue resumo financeiro globalmente antes de decidir acesso.

## Três decisões humanas críticas — gates

1. **Identidade/provisionamento e MFA.** Quem será operador autorizado e qual conta/tenant operacional? Recomendação: conta dedicada, concessão explícita por procedimento restrito com revisão independente e revogação auditada; MFA obrigatório antes de habilitar administração em produção. Alternativa: usuário existente explicitamente escolhido, aceitando vínculo operacional ao tenant; uso somente local até MFA real, pois tela atual de 2FA é placeholder. Não escolher conta nem criar permissão agora.
2. **Validade.** Recomendar vencimento obrigatório para novas ativações/reativações, instante UTC exclusivo (`agora >= expira_em` bloqueia), sem períodos comerciais automáticos; preservar nulos legados até revisão explícita, sem converter silenciosamente. Início no servidor ao ativar; início futuro rejeitado neste recorte. Alternativa: sem prazo permitido apenas por escolha explícita e motivo, não default. Aprovar também tratamento dos nulos existentes: preservados ou regularização assistida; não bloquear todos por migração sem decisão.
3. **Leituras durante bloqueio.** Recomendar negar todo negócio, inclusive GET/export/resumo; permitir contexto/situação e preferências próprias; administração global continua por capacidade, não assinatura. Alternativa: lista explícita de leituras somente do próprio tenant, que exigirá casos de teste/escopo adicionais. Quais exceções, se houver?

## Aceitação e integração

Cobrir matriz anônimo/usuário comum por perfil/superadmin/revogado, métodos/aliases, IDOR entre empresas, token antigo, usuário inativo, tenant do operador suspenso, suspensão sem desativação, fronteiras temporais, null legado, motivo, concorrência e rollback de auditoria. Testes devem verificar que superadmin não ganha acesso financeiro fora do próprio tenant. Nunca testar com contas reais/produção.

Planejamento/documentação pode ocorrer paralelo a Serviços. Nenhuma edição de Serviços/Orçamentos, V04, Docker, testes compartilhados ou build nesta frente. Após aprovação, backend administrativo novo e componentes novos podem ser preparados em arquivos exclusivos mediante coordenação; alterações em segurança/contexto/api/guard, migrações, fixtures compartilhadas, rebuild e testes integrados são **gate serial** após Serviços estabilizar. Revalidar fontes e rotas no gate. Plano correspondente: `docs/superpowers/plans/2026-11-12-superadmin.md`.
