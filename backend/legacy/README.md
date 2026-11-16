# Referência do backend FastAPI

Esta pasta preserva o código e os testes Python anteriores à migração para Java, junto do histórico Alembic. Os arquivos foram mantidos como referência e caminho de recuperação, pois a pasta do projeto ainda não está vinculada a um repositório Git.

O backend atual é compilado pelo `pom.xml` na pasta superior. Antes do primeiro início, exige aplicação manual da V01 em `../src/main/resources/migration/`; não executa SQL nem Flyway no startup. SQLs históricos V1–V10 estão em `sql-migrations/` e o verificador histórico em `scripts/verify-migrations.ps1`. Essa sequência começa com tabelas em inglês e termina com colunas em português, mas mantém tabelas inglesas: NÃO equivale ao esquema atual. Não aplicar junto da V01. O verificador testa apenas a sequência legada em banco descartável; não valida o backend atual.

As importações Python e os caminhos Alembic legados são relativos a esta pasta. Uma eventual recuperação dessa versão exige conferir suas dependências, configuração de banco e autenticação antes de executá-la. A recuperação é uma troca de runtime e exige decisão explícita sobre qual API atende a aplicação.
