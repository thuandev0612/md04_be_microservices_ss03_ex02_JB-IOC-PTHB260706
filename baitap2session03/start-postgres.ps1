[CmdletBinding()]
param(
    [switch]$Stop,
    [string]$PostgresBin = (Join-Path $env:ProgramFiles 'PostgreSQL\18\bin')
)

$ErrorActionPreference = 'Stop'
$port = 55435
$state = Join-Path $env:LOCALAPPDATA 'MicroservicesExercises\session03-baitap2'
$data = Join-Path $state 'pgdata'
$marker = Join-Path $state 'exercise.state'
$tag = 'session03-baitap2-pg18'
$pgCtl = Join-Path $PostgresBin 'pg_ctl.exe'
$initDb = Join-Path $PostgresBin 'initdb.exe'
$psql = Join-Path $PostgresBin 'psql.exe'

foreach ($path in @((Split-Path -Parent $state), $state, $data)) {
    if (Test-Path -LiteralPath $path) {
        $item = Get-Item -LiteralPath $path -Force
        if (-not $item.PSIsContainer -or ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Expected an ordinary directory: $path"
        }
    }
}
if ($Stop -and -not (Test-Path -LiteralPath $state)) { return }
$version = & $pgCtl --version
if ($LASTEXITCODE -ne 0 -or $version -notmatch '\b18\.') { throw 'PostgreSQL 18 is required.' }
[void][IO.Directory]::CreateDirectory($state)
$lock = [IO.File]::Open((Join-Path $state 'setup.lock'), 'OpenOrCreate', 'ReadWrite', 'None')
try {
    $new = -not (Test-Path -LiteralPath $marker -PathType Leaf)
    $running = $false
    if ($new) {
        if (Test-Path -LiteralPath $data) { throw "Refusing to use the unmarked directory: $data" }
    } else {
        $stage = [IO.File]::ReadAllText($marker)
        if ($stage -cnotin @("$tag pending", "$tag ready")) { throw "Unexpected marker: $marker" }
        $versionFile = Join-Path $data 'PG_VERSION'
        if (-not (Test-Path -LiteralPath $versionFile) -or [IO.File]::ReadAllText($versionFile).Trim() -ne '18') {
            throw "Incomplete or unexpected cluster. Inspect $state before retrying."
        }
        & $pgCtl status -D $data | Out-Null
        $code = $LASTEXITCODE
        if ($code -notin @(0, 3)) { throw "pg_ctl status failed ($code)." }
        $running = $code -eq 0
        if ($running) {
            $pidFile = @(Get-Content -LiteralPath (Join-Path $data 'postmaster.pid') -Encoding UTF8)
            if ($pidFile.Count -lt 4 -or [IO.Path]::GetFullPath($pidFile[1]) -ine $data -or $pidFile[3] -ne "$port") {
                throw 'Unexpected data directory or port in postmaster.pid.'
            }
        }
    }
    if ($Stop) {
        if ($running) {
            & $pgCtl stop -D $data -m fast -w
            if ($LASTEXITCODE -ne 0) { throw 'Could not stop the exercise instance.' }
        }
        Write-Output 'The exercise PostgreSQL instance is stopped.'
        return
    }
    if (-not $new -and $stage -ne "$tag ready") { throw "Initialization was interrupted. Inspect $state." }
    if (-not $running) {
        $probe = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, $port)
        try {
            $probe.ExclusiveAddressUse = $true
            $probe.Start()
        } catch {
            throw "Port $port is already in use."
        } finally {
            $probe.Stop()
        }
    }
    if ($new) {
        [IO.File]::WriteAllText($marker, "$tag pending")
        $pwFile = Join-Path $state ([guid]::NewGuid().ToString('N') + '.tmp')
        try {
            [IO.File]::WriteAllText($pwFile, "lab_admin_demo_pw" + [Environment]::NewLine, [Text.Encoding]::ASCII)
            & $initDb -D $data -U lab_admin --encoding=UTF8 --locale=C --auth=scram-sha-256 "--pwfile=$pwFile"
            if ($LASTEXITCODE -ne 0) { throw "initdb failed. Inspect $state." }
        } finally {
            if (Test-Path -LiteralPath $pwFile) { Remove-Item -LiteralPath $pwFile }
        }
    }
    if (-not $running) {
        $log = Join-Path $state 'server.log'
        & $pgCtl start -D $data -l $log -o "-h 127.0.0.1 -p $port" -w -t 60
        if ($LASTEXITCODE -ne 0) { throw "Could not start PostgreSQL. Inspect $log." }
    }
    if ($new) {
        $oldPassword = $env:PGPASSWORD
        try {
            $env:PGPASSWORD = 'lab_admin_demo_pw'
            & $psql -X -w -h 127.0.0.1 -p $port -U lab_admin -d postgres -v ON_ERROR_STOP=1 `
                -c "CREATE ROLE customer_app LOGIN PASSWORD 'customer_demo_pw' NOSUPERUSER NOCREATEDB NOCREATEROLE" `
                -c "CREATE DATABASE customer_db OWNER customer_app" `
                -c "REVOKE ALL ON DATABASE customer_db FROM PUBLIC"
            if ($LASTEXITCODE -ne 0) { throw "Database creation failed. Inspect $state." }
            [IO.File]::WriteAllText($marker, "$tag ready")
        } finally {
            $env:PGPASSWORD = $oldPassword
        }
    }
    Write-Output "customer_db is ready at 127.0.0.1:$port."
} finally {
    $lock.Dispose()
}
