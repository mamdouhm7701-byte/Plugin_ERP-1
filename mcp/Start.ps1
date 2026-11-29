$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (!(Test-Path -LiteralPath "$PSScriptRoot\build\ErpWorker.class")) {
        throw 'Run mcp/Build.ps1 first'
    }
    & node --env-file-if-exists=.env dist/server.js
} finally { Pop-Location }
