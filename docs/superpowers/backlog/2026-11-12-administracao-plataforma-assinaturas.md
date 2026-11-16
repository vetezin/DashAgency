# Administração da plataforma e assinaturas

## Status e prioridade

- Mapeamento preliminar; não é especificação aprovada nem plano de implementação.
- Prioridade solicitada: executar logo após concluir o módulo Serviços.
- Pedido: administrar ativações de assinaturas sem intervenções rotineiras no banco.
- Não implementar neste momento. Decisões abaixo são propostas, salvo indicação explícita.

## Estado atual confirmado

- Perfis de empresa: proprietário, administrador e membro.
- Login chamado `admin` não implica privilégio global. Na Ahri tech, esse usuário é proprietário.
- Não foi encontrado superadministrador, painel administrativo global ou API de ativação de assinaturas.
- Usuário atual pertence obrigatoriamente a uma empresa; administração global precisa de desenho explícito, não apenas reaproveitar perfil de administrador.
- Assinatura contém empresa, plano, status, início e vencimento opcional.
- Contexto informa acesso ativo quando empresa está ativa, assinatura está ativa e vencimento não expirou ou está ausente.
- Não foi encontrado bloqueio central das operações do backend por assinatura. Informar `acesso_ativo` ao frontend não substitui autorização no servidor.
- Em 12/11/2026, assinatura da Ahri tech foi ativada manualmente no Docker local, preservando plano Inicial e vencimento ausente. Nenhum perfil foi elevado.

## Decisão de navegação aprovada

- Usar login normal e aplicação atual; não criar painel/aplicação separados.
- Administração da plataforma dentro de Configurações, visível somente ao superadmin.
- Seções: Empresas, Assinaturas e Auditoria; preservar configurações atuais.
- Permissão global separada de proprietário/administrador/membro da empresa; backend autoriza cada endpoint, não apenas ocultação visual.
- Mesmo login não concede acesso automático aos dados financeiros de outras empresas.
- Provisionamento inicial, MFA, política de validade e consultas durante bloqueio continuam pendentes.

## Resultado esperado proposto

Operador autorizado da plataforma consegue localizar empresa, consultar assinatura e executar ações administrativas auditadas. Usuários das empresas continuam restritos à própria empresa e não podem obter poderes globais.

## Recorte inicial recomendado

### 1. Identidade e autorização da plataforma

- Separar autorização global dos perfis proprietário/administrador/membro.
- Definir como provisionar primeiro operador por procedimento controlado, sem cadastro público ou senha padrão.
- Impedir que endpoints de empresa atribuam privilégios globais.
- Revalidar permissões administrativas no backend e impedir acesso direto por URL/API sem autorização.
- Decidir exigência de MFA e proteção reforçada antes de uso em produção.

### 2. Consulta administrativa

- Listagem paginada de empresas com busca e filtros por situação da empresa/assinatura.
- Detalhe com plano, status, início, vencimento e histórico administrativo.
- Exibir apenas dados necessários; não expor senhas, tokens ou conteúdo financeiro das empresas.
- Reutilizar convenção externa de paginação `page`/`size`.

### 3. Gestão manual de assinatura

- Ativar assinatura pendente.
- Suspender acesso e reativar conforme transições previamente definidas.
- Definir ou prorrogar validade, incluindo política explícita para vencimento ausente.
- Exigir motivo e confirmação nas alterações sensíveis.
- Validar datas, transições e concorrência; operação e auditoria devem ser consistentes em transação.
- Distinguir suspensão da assinatura de desativação da empresa; uma não deve alterar a outra implicitamente.
- Alteração de plano fica pendente de decisão sobre escopo e regras comerciais.

### 4. Aplicação efetiva das regras de acesso

- Exigir assinatura válida no backend para operações de negócio protegidas.
- Classificar rotas: públicas, autenticação/contexto, administração da plataforma e operações da empresa.
- Preservar consulta da própria situação e fluxos necessários para regularização, sem liberar dados de negócio indevidamente.
- Definir quais leituras, se houver, continuam permitidas durante suspensão/vencimento.
- Padronizar erro de assinatura inválida, diferenciando de sessão expirada e falta de permissão.
- Frontend apresenta motivo e orientação, mas backend permanece autoridade.
- Suspensão e expiração precisam produzir efeito também em sessões já abertas, conforme política definida.

### 5. Auditoria

- Registrar operador, empresa/assinatura alvo, ação, motivo, instante e valores anteriores/posteriores relevantes.
- Histórico sem edição ou exclusão pela interface administrativa comum.
- Não registrar credenciais, tokens ou dados pessoais desnecessários.
- Definir retenção e acesso ao histórico antes de produção.

## Abordagens para decidir no início da implementação

1. **Área administrativa na aplicação atual, com autorização global separada — recomendação inicial.** Reutiliza interface e infraestrutura; exige separação rigorosa de rotas e permissões no servidor. Identidade global ainda precisa ser definida.
2. **Aplicação administrativa separada.** Maior separação operacional, mas aumenta implantação, autenticação e manutenção. Separar interface não elimina necessidade de autorização no backend.
3. **Ferramenta operacional sem painel.** Menor escopo inicial, mas mantém operação técnica e atende menos ao objetivo de administração cotidiana.

Nenhuma abordagem aprovada ainda. Evitar acrescentar simplesmente um perfil de empresa com acesso irrestrito.

## Fora do recorte inicial proposto

- Gateway de pagamento, cobrança recorrente, webhooks e emissão fiscal.
- Impersonação de usuários ou acesso irrestrito aos dados financeiros das empresas.
- Exclusão definitiva de empresas e limpeza de dados.
- Mudança automática de plano, rateio, descontos e regras comerciais não definidas.
- Refatoração do módulo Serviços ou de seus contratos sem necessidade demonstrada.

## Decisões pendentes

Resolver ao retomar, sem bloquear Serviços agora:

1. Quem poderá operar a plataforma e como será provisionado o primeiro acesso?
2. Identidade administrativa separada ou usuário existente com concessão global explícita?
3. Ativação exige vencimento? Há períodos comerciais definidos ou concessão manual?
4. Quais operações ficam disponíveis para empresa pendente, suspensa ou vencida?
5. Cancelamento, troca de plano e reativação entram na primeira entrega?
6. MFA será obrigatório para operadores? Qual mecanismo disponível?

## Pontos de código a investigar ao retomar

- `backend/src/main/java/com/agencia/financeiro/assinatura/`: modelo, enum, repositório e serviço.
- `backend/src/main/java/com/agencia/financeiro/autenticacao/`: contexto, configuração de segurança, conversor de autenticação e permissões.
- `backend/src/main/java/com/agencia/financeiro/usuario/`: vínculo obrigatório com empresa e perfis atuais.
- `backend/src/main/java/com/agencia/financeiro/empresa/` e `plano/`: situação da empresa e catálogo de planos.
- `frontend/components/auth/dashboard-auth-guard.tsx` e `frontend/app/login/page.tsx`: sessão e tratamento do contexto de assinatura.
- Mecanismo de evolução do banco e testes de isolamento existentes: confirmar antes de desenhar migrações.

## Critérios de aceite propostos

- Proprietário, administrador e membro não acessam administração global, inclusive por chamada direta à API.
- Operador autorizado ativa assinatura sem SQL manual; dados de outras empresas não são alterados.
- Ativação, suspensão e prorrogação geram auditoria correta; falhas não deixam alteração parcial.
- Assinatura pendente/suspensa/vencida bloqueia operações conforme política aprovada no servidor, inclusive com sessão prévia.
- Limites de validade, fuso horário, datas inválidas, repetição de ação e concorrência têm comportamento definido e testado.
- Ausência de vencimento não é introduzida implicitamente por formulário ou API.
- Usuários comuns continuam isolados por empresa; operador não recebe acesso automático ao conteúdo financeiro.
- Frontend trata erros e estados administrativos, com acessibilidade e confirmação de ações sensíveis.

## Ordem sugerida após Serviços

1. Confirmar decisões pendentes e aprovar escopo/desenho.
2. Planejar identidade global, evolução do banco, autorização e auditoria.
3. Implementar backend com testes de acesso, isolamento, validade e transações.
4. Implementar interface administrativa e tratamento de assinatura no frontend.
5. Validar integração, fluxos no navegador e revisão de segurança.
6. Documentar provisionamento do primeiro operador e procedimento operacional.

## Limites deste mapeamento

Documento baseado na investigação da sessão de 12/11/2026. Não inclui código novo, migração, criação de operador ou nova mudança de dados. Revalidar estado do projeto ao retomar. Repositório sem Git nesta sessão; nenhum commit criado.
