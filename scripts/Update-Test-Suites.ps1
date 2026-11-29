# Refresh organized screen XML and its catalogue using local compilation only.
param([string]$JdkHome)
$ErrorActionPreference='Stop'
$taskProject=Split-Path $PSScriptRoot -Parent
if(-not $JdkHome){
 $taskJdks=Join-Path $env:USERPROFILE '.jdks'
 $taskJdk=Get-ChildItem -LiteralPath $taskJdks -Directory | Where-Object Name -Like '*21*' | Sort-Object Name -Descending | Select-Object -First 1
 if($taskJdk){$JdkHome=$taskJdk.FullName}
}
if(-not $JdkHome){throw 'Provide -JdkHome with the Java 21 installation directory.'}
$taskJava=Join-Path $JdkHome 'bin/java.exe'
$taskJavac=Join-Path $JdkHome 'bin/javac.exe'
$taskBuild=Join-Path $taskProject 'target/suite-catalog-build'
Push-Location $taskProject
try {
 & mvn --batch-mode --no-transfer-progress "-Derp.build.directory=$taskBuild" -DskipTests test-compile
 if($LASTEXITCODE -ne 0){throw 'Local compilation failed; suite files were not regenerated.'}
 & mvn --batch-mode --no-transfer-progress dependency:build-classpath '-Dmdep.includeScope=test' "-Dmdep.outputFile=$taskBuild/dependencies.txt"
 if($LASTEXITCODE -ne 0){throw 'Could not resolve the local test classpath.'}
 $taskCp=(Join-Path $taskBuild 'test-classes')+';'+(Join-Path $taskBuild 'classes')+';'+(Get-Content -LiteralPath (Join-Path $taskBuild 'dependencies.txt') -Raw).Trim()
 $taskHelpers=Join-Path $taskBuild 'catalog-helper'
 New-Item -ItemType Directory -Path $taskHelpers -Force | Out-Null
 & $taskJavac -proc:none -encoding UTF-8 -cp $taskCp -d $taskHelpers scripts/DocumentationSuiteInventory.java
 if($LASTEXITCODE -ne 0){throw 'Inventory helper compilation failed.'}
 & $taskJava -Xmx256m -cp "$taskHelpers;$taskCp" DocumentationSuiteInventory
 if($LASTEXITCODE -ne 0){throw 'Source inventory failed; suite files were not regenerated.'}
 & python scripts/organize_test_suites.py
 if($LASTEXITCODE -ne 0){throw 'Suite generation failed.'}
} finally {Pop-Location}
