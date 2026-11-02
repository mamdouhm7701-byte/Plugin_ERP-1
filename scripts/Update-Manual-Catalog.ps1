# Refresh the current catalogue and both deliverables without changing case IDs.
param([string]$NodePath)
$ErrorActionPreference='Stop'
$taskProject=Split-Path $PSScriptRoot -Parent
Push-Location $taskProject
try {
 if(-not $NodePath){
  $taskModules=Get-Item -LiteralPath (Join-Path $taskProject 'outputs/erp-manual-20261102/node_modules') -ErrorAction SilentlyContinue
  if($taskModules.Target){$NodePath=Join-Path (Split-Path $taskModules.Target -Parent) 'bin/node.exe'}
  if(-not $NodePath -or -not(Test-Path -LiteralPath $NodePath)){
   $taskRuntime=Get-ChildItem -LiteralPath 'C:/Program Files/WindowsApps' -Filter 'OpenAI.CodexPrimaryRuntime.*' -Directory | Sort-Object Name -Descending | Select-Object -First 1
   if($taskRuntime){$NodePath=Join-Path $taskRuntime.FullName 'dependencies/node/bin/node.exe'}
  }
 }
 if(-not $NodePath){throw 'Provide the bundled runtime NodePath.'}
 if(-not(Test-Path -LiteralPath $NodePath)){throw 'Provide the bundled runtime NodePath.'}
 python scripts/build_manual_catalog.py
 if($LASTEXITCODE -ne 0){throw 'Manual catalogue update failed.'}
 python outputs/erp-manual-20261102/build_html.py
 if($LASTEXITCODE -ne 0){throw 'Manual HTML update failed.'}
 & $NodePath outputs/erp-manual-20261102/build.mjs
 if($LASTEXITCODE -ne 0){throw 'Manual workbook update failed.'}
} finally {Pop-Location}
