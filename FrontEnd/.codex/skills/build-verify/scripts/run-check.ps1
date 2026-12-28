$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$repoRoot = Resolve-Path (Join-Path -Path $PSScriptRoot -ChildPath '..\..\..\..\..')
$clientPath = Join-Path -Path $repoRoot -ChildPath 'FrontEnd/client'

if (-not (Test-Path $clientPath)) {
  Write-Error "FrontEnd/client not found at $clientPath"
}

Push-Location $clientPath
try {
  Write-Host "==> npm run lint" -ForegroundColor Cyan
  npm run lint

  Write-Host "==> npm run build" -ForegroundColor Cyan
  npm run build

  Write-Host "All checks passed." -ForegroundColor Green
} finally {
  Pop-Location
}
