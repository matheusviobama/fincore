$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '../frontend')
try {
    npm.cmd start
    if ($LASTEXITCODE -ne 0) { throw "Frontend falhou ($LASTEXITCODE)." }
} finally {
    Pop-Location
}
