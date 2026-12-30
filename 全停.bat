@echo off
chcp 65001 >nul
title Tour Platform - Stop All (Full)
cd /d "%~dp0"

echo ============================================
echo   Tour Platform - Full Stop
echo   Java services + Nacos + Docker Desktop
echo   + Ollama + MySQL80 + Redis
echo ============================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-all-full.ps1" %*

echo.
echo This window closes in 8 seconds ...
timeout /t 8 >nul
