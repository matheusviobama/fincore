$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '../frontend')
try {
    npm.cmd ci
    if ($LASTEXITCODE -ne 0) { throw "Instalacao npm falhou ($LASTEXITCODE)." }
    npm.cmd run build
    if ($LASTEXITCODE -ne 0) { throw "Build Angular falhou ($LASTEXITCODE)." }
} finally {
    Pop-Location
}

Push-Location (Join-Path $PSScriptRoot '../backend')
try {
    .\mvnw.cmd -Pintegrated clean verify
    if ($LASTEXITCODE -ne 0) { throw "Build integrado falhou ($LASTEXITCODE)." }
} finally {
    Pop-Location
}
