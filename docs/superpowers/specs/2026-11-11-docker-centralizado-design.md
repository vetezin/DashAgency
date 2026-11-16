# Docker centralizado — desenho aprovado

Aprovado pelo usuário na conversa em 2026-11-11.

## Objetivo
Centralizar infraestrutura em docker/, com partes backend, frontend e banco. Fontes únicas permanecem em backend/ e frontend/, editáveis no IntelliJ.

## Abordagens
Escolhida: Docker Compose centralizado reutilizando fontes locais. Rejeitada: cópias de código dentro de docker/, pois divergiriam. Apenas execução local não atende à stack completa em containers.

## Modos
- Stack completa: PostgreSQL, backend Java 21 e frontend Next.js em containers.
- Desenvolvimento frontend: bind mount e hot reload.
- Desenvolvimento Java: backend Docker com rebuild e debug remoto restrito a loopback; alternativamente Java executado pelo IntelliJ com backend container parado, usando mesmo PostgreSQL.
- IntelliJ: instruções de Services/Compose e Remote JVM Debug, sem presumir edição ou plugin disponível.

## Restrições
Sem instalar dependências, alterar dados reais, apagar volumes, inicializar Git ou duplicar esquema SQL. Preservar identidade efetiva do projeto Compose/volume existente; engine indisponível é bloqueio para afirmar validação runtime. Não copiar segredos para imagens nem expor debugger publicamente. Banco usa imagem oficial PostgreSQL 16. Documentar portas, working directory e configuração por ambiente. Não alterar regras de domínio.
