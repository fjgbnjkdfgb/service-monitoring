param(
    [string]$HostName = $(if ($env:PGHOST) { $env:PGHOST } else { "localhost" }),
    [int]$Port = $(if ($env:PGPORT) { [int]$env:PGPORT } else { 5432 }),
    [string]$Database = $(if ($env:PGDATABASE) { $env:PGDATABASE } else { "service_monitoring" }),
    [string]$UserName = $(if ($env:PGUSER) { $env:PGUSER } else { "postgres" }),
    [string]$Password = $(if ($env:PGPASSWORD) { $env:PGPASSWORD } else { "postgres" }),
    [string]$BackupDir = $(Join-Path (Split-Path $PSScriptRoot -Parent) "backups"),
    [string]$PgBin = $(if ($env:PG_BIN) { $env:PG_BIN } else { "" })
)

$ErrorActionPreference = "Stop"
if ([string]::IsNullOrWhiteSpace($PgBin)) {
    $pgDumpCmd = Get-Command pg_dump -ErrorAction SilentlyContinue
    $pgBin = if ($pgDumpCmd) { Split-Path $pgDumpCmd.Source -Parent } else { "C:\Program Files\PostgreSQL\17\bin" }
}
$pgDump = Join-Path $PgBin "pg_dump.exe"
$psql = Join-Path $PgBin "psql.exe"
if (-not (Test-Path $pgDump)) { throw "pg_dump не найден: $pgDump. Укажите PG_BIN." }
if (-not (Test-Path $psql)) { throw "psql не найден: $psql. Укажите PG_BIN." }

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$env:PGPASSWORD = $Password
$env:PGTZ = "UTC"

function Invoke-Sql([string]$Sql) {
    & $psql -h $HostName -p $Port -U $UserName -d $Database -X -q -v ON_ERROR_STOP=1 -Atc $Sql | Out-String
}

$startedAt = (Get-Date).ToUniversalTime()
$stamp = $startedAt.ToString("yyyyMMdd_HHmmss")
$filePath = Join-Path $BackupDir ("service_monitoring_{0}.dump" -f $stamp)
$startedSql = $startedAt.ToString("yyyy-MM-dd HH:mm:ss.ffffff")
$logId = (Invoke-Sql ("INSERT INTO backup_log (started_at, backup_type, file_path, status, message) VALUES ('{0}', 'FULL', '{1}', 'STARTED', 'Запущено резервное копирование') RETURNING id;" -f $startedSql, ($filePath -replace "'", "''"))).Trim()
$sw = [System.Diagnostics.Stopwatch]::StartNew()
try {
    & $pgDump -h $HostName -p $Port -U $UserName -d $Database -Fc -f $filePath 2>&1 | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "pg_dump завершился с кодом $LASTEXITCODE" }
    $sw.Stop()
    $size = (Get-Item $filePath).Length
    $finishedSql = (Get-Date).ToUniversalTime().ToString("yyyy-MM-dd HH:mm:ss.ffffff")
    $duration = [long]$sw.ElapsedMilliseconds
    $msg = "Резервная копия создана успешно"
    $sql = "UPDATE backup_log SET finished_at = '{0}', file_size_bytes = {1}, duration_ms = {2}, status = 'SUCCESS', message = '{3}' WHERE id = {4};" -f $finishedSql, $size, $duration, $msg, $logId
    Invoke-Sql $sql | Out-Null
    Write-Output ("BACKUP SUCCESS id={0} file={1} size={2} bytes duration={3} ms" -f $logId, $filePath, $size, $duration)
} catch {
    $sw.Stop()
    $finishedSql = (Get-Date).ToUniversalTime().ToString("yyyy-MM-dd HH:mm:ss.ffffff")
    $duration = [long]$sw.ElapsedMilliseconds
    $msg = ($_.Exception.Message -replace "'", "''")
    $sql = "UPDATE backup_log SET finished_at = '{0}', duration_ms = {1}, status = 'FAILED', message = '{2}' WHERE id = {3};" -f $finishedSql, $duration, $msg, $logId
    try { Invoke-Sql $sql | Out-Null } catch {}
    Write-Error ("BACKUP FAILED id={0}: {1}" -f $logId, $_.Exception.Message)
    exit 1
}
