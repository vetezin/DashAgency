# Validação e textos do frontend

Padrão aprovado pelo usuário em 15/11/2026.

## Objetivo
Revisar todas as páginas, formulários e modais: ao enviar, impedir campos inválidos, exibir borda vermelha e mensagem `Campo obrigatório` para ausência de valor, focar e tornar visível primeiro inválido. Valores incorretos recebem mensagens específicas. Correção atualiza erro sem apagar dados. Preservar erros de API, proteção contra envio duplicado e retorno de sucesso.

Revisar português brasileiro em textos visíveis: títulos, menus, botões, rótulos, filtros, confirmações, mensagens e acessibilidade. Não alterar identificadores, rotas, contratos de API, dados ou regras do backend.

## Abordagem
Reutilizar componentes de campos existentes e validação HTML quando aplicável, com tratamento compartilhado de erros/foco. Integrar validadores específicos existentes sem remover regras. Evitar biblioteca nova e validação apenas cosmética. Alternativa descartada: corrigir cada formulário de forma independente, pois duplica lógica e causa divergência. Manter layout e não adicionar confirmações extras indiscriminadamente.

## Escopo e limites
Inclui autenticação/cadastro, dashboard, cadastros, configurações e administração disponível. Recursos desabilitados continuam desabilitados. Nenhuma evolução de orçamento/projeto, banco ou infraestrutura. Não gravar dados reais de negócio em testes sem necessidade/autorização. Testar envios inválidos e interceptar requisições quando necessário.

## Verificação
Testes de validação e regressão; TypeScript; build Docker frontend; Playwright desktop/mobile para foco, campos obrigatórios, correção e falha de envio. Registrar cobertura e limites reais. Sem Git na raiz: sem commit/push.
