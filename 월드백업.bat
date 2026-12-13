@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Backup-Worlds.ps1" -Profile dev
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Backup-Worlds.ps1" -Profile survival
pause
