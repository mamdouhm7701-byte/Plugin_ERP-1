param([switch]$NoOpen)
# Compatibility entry point: use the existing ERP Studio launcher and original runner.
& (Join-Path (Split-Path -Parent $PSScriptRoot) 'scripts/Start-ERPStudio.ps1') -CostV2 -NoOpen:$NoOpen
exit $LASTEXITCODE
