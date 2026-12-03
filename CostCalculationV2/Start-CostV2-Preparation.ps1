param(
    [Parameter(Mandatory=$true)][string]$TestClass,
    [Parameter(Mandatory=$true)][string]$Method,
    [ValidateSet('PricesAverage','LastPrice')][string]$Policy='LastPrice',
    [string]$Variant='',
    [switch]$PrepareOnly
)
$ErrorActionPreference='Stop'
$taskSourceRoot=Split-Path -Parent $PSScriptRoot
$taskRuntimeRelative='target/cost-v2-isolated-runtime/'+[guid]::NewGuid().ToString()
$taskRuntimeRoot=Join-Path $taskSourceRoot $taskRuntimeRelative
$taskJdkCandidates=@($env:JAVA_HOME)
$taskJdkCandidates+=@(Get-ChildItem -LiteralPath (Join-Path $env:USERPROFILE '.jdks') -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object FullName)
$taskJdkHome=$taskJdkCandidates | Where-Object { $_ -and (Test-Path -LiteralPath (Join-Path $_ 'release')) -and (Test-Path -LiteralPath (Join-Path $_ 'bin/jar.exe')) -and (Select-String -LiteralPath (Join-Path $_ 'release') -Pattern '^JAVA_VERSION="21[."]' -Quiet) } | Select-Object -First 1
if (!$taskJdkHome) { throw 'Configured Java 21 toolchain is unavailable' }
$taskJdkBin=Join-Path $taskJdkHome 'bin'
$taskTarget=Get-Content -LiteralPath (Join-Path $PSScriptRoot 'target.json') -Raw | ConvertFrom-Json
if ($taskTarget.mode -ne 'preparation' -or $taskTarget.origin -notin @('http://test.plugin-erp.com:15055','http://test.plugin-erp.com:2346') -or !$taskTarget.authorization -or $taskTarget.integrationAuthorized) { throw 'Explicit authorized isolated cost target required' }
$taskCatalog=Get-Content -LiteralPath (Join-Path $PSScriptRoot 'catalog.json') -Raw | ConvertFrom-Json
if (!($taskCatalog.entries[0].methods -contains ($TestClass+'#'+$Method))) { throw 'Selection is not in the isolated cost catalogue' }
foreach ($taskChild in @('lib','config/branch-profiles','src/main','CostCalculationV2','target')) {
    New-Item -ItemType Directory -Path (Join-Path $taskRuntimeRoot $taskChild) -Force | Out-Null
}
# These read-only input links never include legacy target journals or branch registries.
New-Item -ItemType Junction -Path (Join-Path $taskRuntimeRoot 'src/main/resources') -Target (Join-Path $taskSourceRoot 'src/main/resources') | Out-Null
New-Item -ItemType Junction -Path (Join-Path $taskRuntimeRoot 'CostCalculationV2/evidence') -Target (Join-Path $PSScriptRoot 'evidence') | Out-Null
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'target.json') -Destination (Join-Path $taskRuntimeRoot 'CostCalculationV2/target.json')
$taskEncoding=[Text.UTF8Encoding]::new($false)
$taskDescriptor=@{purpose='COST_V2_ISOLATED_PREPARATION';sourceRoot=$taskSourceRoot;runtimeRoot=$taskRuntimeRoot;credentialPersistence=$false;legacyJournalsLinked=$false} | ConvertTo-Json
$taskRequest=@{testClass=$TestClass;method=$Method;policy=$Policy;variant=$Variant} | ConvertTo-Json
[IO.File]::WriteAllText((Join-Path $taskRuntimeRoot 'runtime.json'),$taskDescriptor,$taskEncoding)
[IO.File]::WriteAllText((Join-Path $taskRuntimeRoot 'request.json'),$taskRequest,$taskEncoding)
# Keep native Java arguments relative: the inherited working directory supports Unicode,
# while this Windows Java toolchain converts non-ASCII command-line paths to question marks.
Push-Location -LiteralPath $taskSourceRoot
try {
    foreach ($taskSnapshot in @(@('test-classes','tests.jar'),@('classes','main.jar'))) {
        & (Join-Path $taskJdkBin 'jar.exe') --create --file ($taskRuntimeRelative+'/lib/'+$taskSnapshot[1]) -C ('target/cost-v2-workspace/'+$taskSnapshot[0]) .
        if ($LASTEXITCODE -ne 0) { throw 'Compiled class snapshot failed; runtime retained' }
    }
} finally { Pop-Location }
$taskDependencies=(Get-Content -LiteralPath (Join-Path $taskSourceRoot 'target/cost-v2-workspace/classpath.txt') -Raw).Trim()
$taskClasspath='lib/tests.jar;lib/main.jar;'+$taskDependencies
$taskMode=if ($PrepareOnly) {'--check'} else {'--run'}
Push-Location -LiteralPath $taskRuntimeRoot
try {
    & (Join-Path $taskJdkBin 'java.exe') '-Dreport.mail.enabled=false' -cp $taskClasspath SuiteSupport.CostV2PreparationRuntime $taskMode
    if ($LASTEXITCODE -ne 0) { throw ('Scoped preparation did not complete successfully; preserve '+$taskRuntimeRoot) }
} finally { Pop-Location }
Write-Output ('Runtime preserved: '+$taskRuntimeRoot)
