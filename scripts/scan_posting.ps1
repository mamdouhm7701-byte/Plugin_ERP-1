param(
    [switch]$Refresh,
    [string]$Plan,
    [string[]]$Kinds = @('all'),
    [string]$JavaHome = $env:JAVA_HOME,
    [ValidateSet('PERIODIC','CONTINUOUS')][string[]]$Inventory = @('PERIODIC','CONTINUOUS'),
    [ValidateRange(1,2)][int]$Sessions = 2
)
$ErrorActionPreference = 'Stop'
if (!$Refresh) {
    python scripts/posting_results.py
    if ($LASTEXITCODE -ne 0) {exit $LASTEXITCODE}
    python scripts/ui_archive.py
    exit $LASTEXITCODE
}
if (!$JavaHome) {
    $JavaHome = (Get-ChildItem "$HOME/.jdks" -Directory -Filter '*21*' | Select-Object -First 1).FullName
}
$java = if ($JavaHome) { Join-Path $JavaHome 'bin/java' } else { 'java' }
mvn -o test-compile dependency:build-classpath "-Dmdep.outputFile=target/scan-cp.txt"
if ($LASTEXITCODE -ne 0) {throw 'Build failed'}
$sep = [IO.Path]::PathSeparator
$cp = @('target/test-classes','target/classes',(Get-Content target/scan-cp.txt -Raw).Trim()) -join $sep
$previous = $env:ERP_UI_SCAN
$scope = $env:ERP_POSTING_SCOPE
$selection = $env:ERP_POSTING_KINDS
try {
    foreach ($iteration in 1..$Sessions) {
        $methods = if ($Plan) { 'routes' } else { $Inventory }
        foreach ($method in $methods) {
            $env:ERP_UI_SCAN = [guid]::NewGuid().ToString()
            $path = "target/ui/archive/$env:ERP_UI_SCAN"
            Write-Output "$method $path"
            if ($Plan) {
                $expected = @(Get-Content $Plan -Raw | ConvertFrom-Json | ForEach-Object { $_.route }).Count
                if (!$expected) {throw 'Empty plan'}
                & $java -cp $cp '-DEnvironment=Cloud' '-DTenant=Demo' '-DExecutionType=LocalHeadless' '-Dbranch.profile=demo-public-reference' SuiteSupport.UiScanCommand $Plan
                if ($LASTEXITCODE -ne 0) {throw "Route scan failed $path"}
            } else {
                $env:ERP_POSTING_SCOPE = 'full'
                $env:ERP_POSTING_KINDS = $Kinds -join ','
                & $java -cp $cp SuiteSupport.PostingScan $method
                if ($LASTEXITCODE -ne 0) {throw "Run failed $path"}
                $result = Get-Content "$path/run/round-completion.json" -Raw | ConvertFrom-Json
                if (!$result.cleaned -or $result.stopped -or $result.exitCode -ne 0) {throw "Check cleanup $path"}
            }
            $captures = @(Get-ChildItem $path -Filter *.json)
            if ($Plan -and $captures.Count -ne $expected) {throw "Missing checkpoints $path"}
            if (!$Plan) {
                python scripts/posting_results.py --verify $env:ERP_UI_SCAN $method
                if ($LASTEXITCODE -ne 0) {throw "Incomplete document coverage $path"}
            }
        }
    }
} finally {
    $env:ERP_UI_SCAN = $previous
    $env:ERP_POSTING_SCOPE = $scope
    $env:ERP_POSTING_KINDS = $selection
}
python scripts/posting_results.py
if ($LASTEXITCODE -ne 0) {exit $LASTEXITCODE}
python scripts/ui_archive.py
exit $LASTEXITCODE
