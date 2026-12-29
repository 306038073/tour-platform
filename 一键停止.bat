@echo off
chcp 65001 >nul
title Tour Platform - Stop
cd /d "%~dp0"

echo ============================================
echo   Tour Platform - Stop All
echo ============================================
echo.

echo Stopping the 8 backend services AND the Nacos container ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-all.ps1" -WithNacos

echo.
echo Done. MySQL / Redis are Windows services, see README to stop them too.
echo (Want to stop only the Java services and keep Nacos? run: scripts\stop-all.ps1)
echo This window closes in 5 seconds ...
timeout /t 5 >nul
