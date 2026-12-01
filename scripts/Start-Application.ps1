$ErrorActionPreference = 'Stop'
$jar = Join-Path $PSScriptRoot '../backend/target/fincore.jar'
if (!(Test-Path -LiteralPath $jar -PathType Leaf)) {
    throw 'Execute Build-Integrated.ps1 primeiro.'
}
java -jar $jar '--spring.profiles.active=local'
if ($LASTEXITCODE -ne 0) { throw "Aplicacao falhou ($LASTEXITCODE)." }
