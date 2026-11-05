# Opens the local desktop launcher. Compiles into its own directory; never starts a live suite automatically.
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
try {
    if (-not (Get-Command java -ErrorAction SilentlyContinue)) { throw 'Java 21 is required. Configure JAVA_HOME and PATH first.' }
    if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) { throw 'Maven is required. Add Maven to PATH first.' }
    Write-Host 'Preparing ERP Desktop. No tests are started during preparation.'
    & mvn --batch-mode --no-transfer-progress '-Derp.build.directory=target/desktop-build' '-DskipTests' test-compile dependency:build-classpath '-Dmdep.outputFile=target/desktop-build/desktop-classpath.txt'
    if ($LASTEXITCODE -ne 0) { throw 'Desktop preparation failed. Review the Maven output above.' }
    $taskBuild = Join-Path (Get-Location) 'target/desktop-build'
    $taskDependencies = (Get-Content -LiteralPath (Join-Path $taskBuild 'desktop-classpath.txt') -Raw).Trim()
    $taskClasspath = @((Join-Path $taskBuild 'test-classes'), (Join-Path $taskBuild 'classes'), $taskDependencies) -join [IO.Path]::PathSeparator
    & java '-Dfile.encoding=UTF-8' '-Dsun.java2d.d3d=false' -cp $taskClasspath SuiteSupport.ErpDesktopLauncher
    if ($LASTEXITCODE -ne 0) { throw 'Desktop launcher exited with an error.' }
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
