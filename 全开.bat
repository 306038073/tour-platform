@echo off
chcp 65001 >nul
title Tour Platform - Start All (Full)
cd /d "%~dp0"

echo ============================================
echo   Tour Platform - Full Start
echo   MySQL80 + Redis + Docker Desktop + Nacos
echo   + Ollama + 8 Java services
echo ============================================
echo.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-all-full.ps1" %*

echo.
echo This window closes in 10 seconds ...
timeout /t 10 >nul
