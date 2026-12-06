# Builds and opens the React Studio in its own window. A live run starts only from its Run button.
param([switch]$NoOpen, [switch]$CostV2)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)

function Get-StudioSha256([string]$Path) {
    $resolvedPath = (Resolve-Path -LiteralPath $Path).ProviderPath
    $stream = [IO.File]::OpenRead($resolvedPath)
    $algorithm = [Security.Cryptography.SHA256]::Create()
    try {
        return [BitConverter]::ToString($algorithm.ComputeHash($stream)).Replace('-', '')
    } finally {
        $algorithm.Dispose()
        $stream.Dispose()
    }
}

try {
    if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
        $studioNodeCandidates = @(
            (Join-Path $env:ProgramFiles 'nodejs/node.exe'),
            (Join-Path $env:LOCALAPPDATA 'Programs/nodejs/node.exe'),
            (Join-Path $env:USERPROFILE '.cache/codex-runtimes/codex-primary-runtime/dependencies/node/bin/node.exe')
        )
        $studioNode = $studioNodeCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
        if ($studioNode) { $env:Path = (Split-Path -Parent $studioNode) + ';' + $env:Path }
    }
    # Prefer the installed JDK that matches pom.xml, ahead of Windows Java shims.
    $studioJdkRoots = @(
        (Join-Path $env:USERPROFILE '.jdks'),
        (Join-Path $env:ProgramFiles 'Java'),
        (Join-Path $env:ProgramFiles 'Eclipse Adoptium')
    )
    $studioJdkCandidates = @($env:JAVA_HOME)
    $studioJdkCandidates += @(Get-ChildItem -LiteralPath $studioJdkRoots -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | ForEach-Object FullName)
    foreach ($studioJdk in $studioJdkCandidates) {
        if (-not $studioJdk) { continue }
        $studioRelease = Join-Path $studioJdk 'release'
        if ((Test-Path -LiteralPath (Join-Path $studioJdk 'bin/java.exe') -PathType Leaf) -and
            (Test-Path -LiteralPath $studioRelease -PathType Leaf) -and
            (Select-String -LiteralPath $studioRelease -Pattern '^JAVA_VERSION="21[."]' -Quiet)) {
            $env:JAVA_HOME = $studioJdk
            $env:Path = (Join-Path $studioJdk 'bin') + ';' + $env:Path
            break
        }
    }
    foreach ($tool in 'node','java','mvn') {
        if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool is required on PATH." }
    }
    $studioTools = Join-Path (Get-Location) 'target/studio-node-tools'
    $studioNpm = Get-Command npm.cmd -ErrorAction SilentlyContinue
    if ($studioNpm) {
        $studioCommand = $studioNpm.Source
        $studioPrefix = @()
    } else {
        $studioCommand = (Get-Command node).Source
        $studioNpmCli = Join-Path $studioTools 'package/bin/npm-cli.js'
        if (-not (Test-Path -LiteralPath $studioNpmCli)) {
            New-Item -ItemType Directory -Force -Path $studioTools | Out-Null
            $studioArchive = Join-Path $studioTools 'npm.tgz'
            Invoke-WebRequest -UseBasicParsing -Uri 'https://registry.npmjs.org/npm/-/npm-11.11.0.tgz' -OutFile $studioArchive
            $studioHash = Get-StudioSha256 $studioArchive
            if ($studioHash -ne 'CBCF4CC03148CCDB586A8BF2093C952F093FB43D5CBC97593C98B67EF8C003B0') { throw 'npm archive failed the integrity check.' }
            & tar -xf $studioArchive -C $studioTools
            if ($LASTEXITCODE -ne 0) { throw 'Could not unpack the local npm CLI.' }
        }
        $studioPrefix = @($studioNpmCli)
    }
    $studioLock = Get-StudioSha256 'studio/package-lock.json'
    $studioInstallMarker = 'studio/node_modules/.studio-lock'
    if (-not (Test-Path -LiteralPath $studioInstallMarker) -or
        (Get-Content -LiteralPath $studioInstallMarker -Raw).Trim() -ne $studioLock) {
        & $studioCommand @studioPrefix --prefix studio ci --no-audit --no-fund
        if ($LASTEXITCODE -ne 0) { throw 'Studio dependencies could not be installed.' }
        Set-Content -LiteralPath $studioInstallMarker -Value $studioLock
    }
    & $studioCommand @studioPrefix --prefix studio run build
    if ($LASTEXITCODE -ne 0) { throw 'React Studio build failed.' }
    $studioBuildRelative = if ($CostV2) { 'target/cost-v2-workspace' } else { 'target/react-studio-build' }
    # Preserve arrays even when there is exactly one argument (Windows PowerShell 5.1).
    $studioMavenProfile = @(if ($CostV2) { '-Pcost-v2-workspace' })
    & mvn --batch-mode --no-transfer-progress @studioMavenProfile "-Derp.build.directory=$studioBuildRelative" '-DskipTests' test-compile dependency:build-classpath "-Dmdep.outputFile=$studioBuildRelative/classpath.txt"
    if ($LASTEXITCODE -ne 0) { throw 'Java runner preparation failed.' }
    $studioBuild = Join-Path (Get-Location) $studioBuildRelative
    $studioDependencies = (Get-Content -LiteralPath (Join-Path $studioBuild 'classpath.txt') -Raw).Trim()
    # Use relative classpath entries so native Java arguments survive non-ASCII project paths.
    $studioClasspath = @((Join-Path $studioBuildRelative 'test-classes'), (Join-Path $studioBuildRelative 'classes'), $studioDependencies) -join [IO.Path]::PathSeparator
    Write-Host 'Keep this window open while ERP Studio is running.'
    $studioArgs = @(if ($NoOpen) { '--no-open' })
    $studioWorkspaceArgs = @(if ($CostV2) { '-Dcostv2.localOnly=true'; '-Dreport.mail.enabled=false' })
    & java '-Dfile.encoding=UTF-8' @studioWorkspaceArgs -cp $studioClasspath SuiteSupport.ReactStudioServer @studioArgs
    exit $LASTEXITCODE
} catch {
    Write-Host $_.Exception.Message -ForegroundColor Red
    exit 1
}
