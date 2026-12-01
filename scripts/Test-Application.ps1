$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '../backend')
try {
    .\mvnw.cmd test
    if ($LASTEXITCODE -ne 0) { throw "Testes do backend falharam ($LASTEXITCODE)." }
} finally {
    Pop-Location
}

Push-Location (Join-Path $PSScriptRoot '../frontend')
try {
    npm.cmd test
    if ($LASTEXITCODE -ne 0) { throw "Testes do frontend falharam ($LASTEXITCODE)." }
} finally {
    Pop-Location
}
