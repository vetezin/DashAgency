# Correção de altura do modal administrativo

## Escopo

Correção visual no Modal compartilhado, sem alterar comandos, validações ou permissões administrativas.

## Reprodução antes da alteração

Playwright, Docker, viewport 1280×720, Configurações > Administração da plataforma > Assinaturas > primeira ação Ativar assinatura. Nenhum comando administrativo submetido.

Asserção executada no navegador:

```js
() => {
  const d = document.querySelector('[role=dialog]')
  const r = d.getBoundingClientRect()
  if (r.top < 16 || r.bottom > innerHeight - 16) {
    throw new Error('Modal fora da viewport: top=' + r.top + ', bottom=' + r.bottom + ', viewport=' + innerHeight)
  }
  return 'PASS'
}
```

Falha observada: `Modal fora da viewport: top=-40, bottom=760, viewport=720`.

## Alteração

`frontend/components/dashboard/modal.tsx`:
- Conteúdo flexível em coluna, altura máxima `calc(100dvh - 2rem)`.
- Cabeçalho não encolhe.
- Corpo pode encolher e rolar verticalmente; mantém acesso aos campos e ações em telas baixas.

Consumidores incluem administração, categorias, serviços, orçamentos e confirmações. Sem nova dependência.

## Verificação concluída

- TypeScript: `frontend/node_modules/.bin/tsc.cmd --noEmit`, exit 0.
- Build de produção Docker concluído. Somente frontend reconstruído/recriado; backend/banco não recriados.
- Playwright desktop 1280×720: modal entre y=16 e y=704; corpo com 601px visíveis, 713px de conteúdo e rolagem de 112px. Cabeçalho visível; Cancelar alcançável entre y=645 e y=687.
- Playwright mobile 390×844: modal entre x=16 e x=374, y=16 e y=828; sem overflow horizontal no modal. Corpo com 725px visíveis, 837px de conteúdo e rolagem de 112px. Cancelar alcançável entre y=769 e y=811.
- Cancelar, Fechar modal e Escape exercitados em desktop e mobile. Fechamento confirmado; overflow do body restaurado ao final.
- Regressão mínima: Nova categoria em desktop abriu entre y=152,5 e y=567,5; Tab permaneceu dentro do diálogo; Cancelar fechou. Nenhuma categoria criada.
- Nenhum comando administrativo confirmado nem alteração persistida durante estes testes.
- Console: apenas erro 404 preexistente em `/_vercel/insights/script.js`; fora do escopo.
- Evidência visual: `modal-administrativo-mobile.png`.

Limites: mobile validado por viewport Chromium, não dispositivo físico; teclado virtual não testado. Demais consumidores do Modal não receberam nova rodada completa. Restauração de foco ao acionador não foi aprovada por esta validação.

Sem Git disponível na raiz; nenhum commit/push.
