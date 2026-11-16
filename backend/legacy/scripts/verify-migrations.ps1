param(
    [int]$Port = 55439,
    [switch]$KeepContainer
)

$ErrorActionPreference = 'Stop'
$containerName = 'dashboard-java-migration-' + (Get-Date -Format 'yyyyMMddHHmmss')
$migrationDirectory = (Resolve-Path (Join-Path $PSScriptRoot '../sql-migrations')).Path
$username = 'migration_test'
$password = 'migration-test-only-password'
$started = $false

function Invoke-TestDocker {
    param([string[]]$DockerArguments)
    $result = & docker @DockerArguments
    if ($LASTEXITCODE -ne 0) {
        throw 'Docker migration test command failed.'
    }
    return $result
}

function Invoke-TestSql {
    param([string]$Database, [string]$Sql)
    Invoke-TestDocker -DockerArguments @('exec', $containerName, 'psql', '--quiet', '-U', $username,
        '-d', $Database, '-v', 'ON_ERROR_STOP=1', '-c', $Sql)
}

function Invoke-Migrations {
    param([string]$Database, [int]$First, [int]$Last)
    foreach ($version in $First..$Last) {
        $migration = Get-ChildItem -LiteralPath $migrationDirectory -Filter "V${version}__*.sql"
        if (@($migration).Count -ne 1) {
            throw "Expected one SQL migration for V$version."
        }
        Invoke-TestDocker -DockerArguments @('exec', $containerName, 'psql', '--quiet', '-U', $username,
            '-d', $Database, '-v', 'ON_ERROR_STOP=1', '-f', "/migrations/$($migration.Name)")
    }
}

try {
    Invoke-TestDocker -DockerArguments @('run', '--detach', '--name', $containerName,
        '--publish', "127.0.0.1:${Port}:5432", '--env', "POSTGRES_USER=$username",
        '--env', "POSTGRES_PASSWORD=$password", '--env', 'POSTGRES_DB=dashboard_migration',
        '--mount', "type=bind,source=$migrationDirectory,target=/migrations,readonly", 'postgres:16-alpine')
    $started = $true
    $ready = $false
    foreach ($attempt in 1..30) {
        & docker exec $containerName pg_isready -U $username -d dashboard_migration 2>&1 | Out-Null
        if ($LASTEXITCODE -eq 0) {
            $ready = $true
            break
        }
        Start-Sleep -Seconds 1
    }
    if (-not $ready) {
        throw 'The disposable PostgreSQL instance did not become ready.'
    }

    Invoke-TestSql -Database 'dashboard_migration' -Sql 'CREATE DATABASE sql_fresh;'
    Invoke-TestSql -Database 'dashboard_migration' -Sql 'CREATE DATABASE sql_legacy;'
    Invoke-Migrations -Database 'sql_fresh' -First 1 -Last 10
    Invoke-Migrations -Database 'sql_legacy' -First 1 -Last 5

    $seed = @'
INSERT INTO companies (name) VALUES ('Synthetic legacy agency');
INSERT INTO users (company_id, name, email, password_hash) VALUES
    (1, 'Synthetic owner', 'alpha@example.test', 'synthetic-password-hash'),
    (1, 'Synthetic user', 'alpha@other.test', 'synthetic-password-hash');
INSERT INTO clients (company_id, name, email) VALUES (1, 'Synthetic client', 'client@example.test');
INSERT INTO projects (company_id, client_id, name, status) VALUES (1, 1, 'Synthetic project', 'active');
INSERT INTO categories (company_id, name, type) VALUES (1, 'Synthetic cost', 'expense');
INSERT INTO revenues (company_id, client_id, project_id, amount, due_date, status)
VALUES (1, 1, 1, 123.45, '2026-11-10', 'pending');
INSERT INTO expenses (company_id, project_id, category_id, amount, due_date, status)
VALUES (1, 1, 1, 34.56, '2026-11-10', 'pending');
'@
    Invoke-TestSql -Database 'sql_legacy' -Sql $seed
    Invoke-Migrations -Database 'sql_legacy' -First 6 -Last 8
    Invoke-TestSql -Database 'sql_legacy' -Sql 'UPDATE expenses SET category_id = NULL;'
    Invoke-Migrations -Database 'sql_legacy' -First 9 -Last 10

    $assertions = @'
DO $$
BEGIN
    IF (SELECT COUNT(*) FROM users WHERE nome_usuario IN ('alpha', 'alpha-2')) <> 2 THEN
        RAISE EXCEPTION 'Legacy usernames were not preserved and deduplicated';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM revenues WHERE id = 1 AND valor = 123.45
            AND valor_total = 123.45 AND numero_parcela = 1 AND quantidade_parcelas = 1
            AND grupo_parcelamento_id IS NOT NULL AND categoria_id IS NOT NULL) THEN
        RAISE EXCEPTION 'Revenue history or installment fields were lost';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM expenses WHERE id = 1 AND valor = 34.56
            AND valor_total = 34.56 AND numero_parcela = 1 AND quantidade_parcelas = 1
            AND grupo_parcelamento_id IS NOT NULL AND categoria_id IS NOT NULL) THEN
        RAISE EXCEPTION 'Expense history or installment fields were lost';
    END IF;
    IF (SELECT COUNT(*) FROM plans WHERE codigo = 'starter' AND ativo) <> 1 THEN
        RAISE EXCEPTION 'The starter plan is missing';
    END IF;
    IF (SELECT COUNT(*) FROM companies) <> 1 OR (SELECT COUNT(*) FROM projects) <> 1 THEN
        RAISE EXCEPTION 'Legacy row counts changed';
    END IF;
END $$;
'@
    Invoke-TestSql -Database 'sql_legacy' -Sql $assertions
    $freshSchema = Invoke-TestDocker -DockerArguments @('exec', $containerName, 'pg_dump', '-U', $username,
        '-d', 'sql_fresh', '--schema-only', '--no-owner', '--no-privileges')
    $legacySchema = Invoke-TestDocker -DockerArguments @('exec', $containerName, 'pg_dump', '-U', $username,
        '-d', 'sql_legacy', '--schema-only', '--no-owner', '--no-privileges')
    $freshSchema = $freshSchema | Where-Object { $_ -notmatch '^\\(un)?restrict ' }
    $legacySchema = $legacySchema | Where-Object { $_ -notmatch '^\\(un)?restrict ' }
    if (Compare-Object $freshSchema $legacySchema) {
        throw 'Fresh and upgraded PostgreSQL schemas differ.'
    }
    Write-Output 'PASS: ten SQL migrations, legacy data preservation, and matching fresh/upgraded schemas.'
    if ($KeepContainer) {
        Write-Output "Container retained: $containerName"
        Write-Output "JDBC: jdbc:postgresql://localhost:$Port/dashboard_migration"
        Write-Output "Disposable test credentials: $username / $password"
    }
} finally {
    if ($started -and -not $KeepContainer) {
        Invoke-TestDocker -DockerArguments @('rm', '--force', '--volumes', $containerName)
    }
}
