@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0..\scripts\Start-ERPStudio.ps1" -CostV2
if errorlevel 1 pause
