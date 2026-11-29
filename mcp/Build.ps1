$ErrorActionPreference = 'Stop'
$taskRoot = Split-Path -Parent $PSScriptRoot
Push-Location $taskRoot
try {
    & mvn -q -DskipTests compile dependency:build-classpath '-Dmdep.outputFile=mcp/build/classpath.txt' '-Dmdep.includeScope=compile'
    if ($LASTEXITCODE -ne 0) { throw 'Maven compilation failed' }
    $taskDependencies = (Get-Content -LiteralPath "$PSScriptRoot\build\classpath.txt" -Raw).Trim()
    $taskClasspath = "$taskRoot\target\classes;$taskDependencies"
    & javac -encoding UTF-8 --release 21 -cp $taskClasspath -d "$PSScriptRoot\build" "$PSScriptRoot\java\ErpWorker.java"
    if ($LASTEXITCODE -ne 0) { throw 'ERP worker compilation failed' }
    Set-Location $PSScriptRoot
    & npm ci
    if ($LASTEXITCODE -ne 0) { throw 'Dependency installation failed' }
    & npm run build
    if ($LASTEXITCODE -ne 0) { throw 'MCP compilation failed' }
} finally { Pop-Location }
