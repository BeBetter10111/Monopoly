# Run from the ROOT of your Monopoly repository (PowerShell):
#   powershell -ExecutionPolicy Bypass -File ..\monopoly-update-3\apply.ps1
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path

if (-not (Test-Path 'pom.xml') -or -not (Test-Path 'frontend')) {
  Write-Error 'Run this from the repository root (the folder with pom.xml and frontend\).'
}

# 1. Delete first (files that were committed in the wrong place).
Get-Content (Join-Path $here 'DELETED_FILES.txt') | Where-Object { $_ -ne '' } | ForEach-Object {
  git rm -q --ignore-unmatch -- $_ 2>$null
  if (Test-Path $_) { Remove-Item -Force $_ }
}

# 2. Copy the new / changed files, keeping their folders (including the hidden .github folder).
$src = Join-Path $here 'files'
Get-ChildItem -Path $src -Recurse -Force -File | ForEach-Object {
  $rel = $_.FullName.Substring($src.Length + 1)
  $dest = Join-Path (Get-Location) $rel
  New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
  Copy-Item -Force $_.FullName $dest
}

Write-Host 'Done. Now check:'
Write-Host '  mvn test'
Write-Host '  cd frontend; npm install; npm run build'
Write-Host 'Then: git add -A; git status   (review before committing)'
