@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Analyze-Logs.ps1" -Profile dev
explorer.exe "%~dp0reports"
