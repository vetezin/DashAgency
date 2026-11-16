# Carga demonstrativa — Ahri tech — 12/11/2026

## Contexto confirmado por API

- Backend existente: `http://localhost:8000`.
- Autenticação e consulta de usuário atual: HTTP 200.
- Empresa: **16 — Ahri tech**, status `ativo`.
- Perfil: `proprietario`.
- Assinatura: **16**, status `ativo`, acesso ativo, plano `starter`, sem expiração.
- Nenhuma credencial, token ou dado pessoal incluído neste registro.

## Inventário anterior à carga

Consultas autenticadas com `page=1&size=100`, todas HTTP 200:

| Recurso | Total existente |
| --- | ---: |
| Clientes | 0 |
| Projetos | 0 |
| Categorias | 0 |
| Orçamentos | 0 |
| Receitas | 0 |
| Despesas | 0 |

Totais consultados de orçamentos, receitas e despesas: **R$ 0,00**. Recebido, pago, pendente e cancelado também zerados.

## Bloqueio antes da primeira criação

A API de clientes exige `documento` não nulo (`ClienteRequest`) e o normalizador rejeita qualquer valor que não seja CPF/CNPJ com dígitos verificadores válidos (`ValidacaoCadastro.normalizarDocumento`). Telefone também é obrigatório e exige 10 ou 11 dígitos.

A autorização proíbe CPF/CNPJ reais. Não existe, nos contratos examinados, modo demonstrativo ou identificador fictício reservado. Gerar número com dígitos verificadores válidos não prova que ele não pertence a pessoa/empresa real. Portanto, não foram enviados números arbitrários, documentos inválidos, nem tentativas de contornar validações.

Projetos dependem de clientes; receitas e despesas dependem de projetos. Carga interrompida antes de qualquer mutação, conforme instrução de parar se as APIs não permitirem carga nas condições autorizadas.

## Resultado

- Registros criados: **0**. IDs criados: **nenhum**.
- Nenhum registro excluído ou sobrescrito.
- Nenhuma outra empresa consultada ou alterada.
- Código do produto, infraestrutura, assinatura e plano não alterados.
- Não houve pagamentos nem obrigações reais.
- Dashboard pós-carga e navegador não validados: não houve carga.
- Git indisponível neste diretório; sem commit.

## Continuidade necessária

Fornecer documentos de teste oficialmente reservados/garantidamente não reais compatíveis com as validações atuais, ou resolver explicitamente a restrição de documentos antes da carga. Não é necessário atualizar a interface: dados permanecem inalterados.
