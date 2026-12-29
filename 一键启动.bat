@echo off
chcp 65001 >nul
title Tour Platform - Start
cd /d "%~dp0"

echo ============================================
echo   Tour Platform - Start All
echo   1. Check MySQL / Redis services
echo   2. Start Nacos (Docker container)
echo   3. Start the 8 services
echo ============================================
echo.

echo [1/3] Checking MySQL80 and Redis services ...
sc query MySQL80 >nul 2>&1
if errorlevel 1 (
    echo   [WARN] MySQL80 service not found, is MySQL installed?
) else (
    sc query MySQL80 | findstr /C:"RUNNING" >nul
    if errorlevel 1 (
        echo   MySQL80 not running, trying to start ...
        net start MySQL80 >nul 2>&1
    ) else (
        echo   MySQL80 running
    )
)
sc query Redis >nul 2>&1
if errorlevel 1 (
    echo   [INFO] Redis service not found (not needed at this stage)
) else (
    sc query Redis | findstr /C:"RUNNING" >nul
    if errorlevel 1 (
        echo   Redis not running, trying to start ...
        net start Redis >nul 2>&1
    ) else (
        echo   Redis running
    )
)

echo.
echo [2/3] Starting Nacos ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-nacos.ps1"
if errorlevel 1 (
    echo   [ERROR] Nacos failed to start, press any key to exit
    pause
    exit /b 1
)

echo.
echo [3/3] Starting the 8 backend services ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-all.ps1"
if errorlevel 1 (
    echo   [ERROR] start-all failed, press any key to exit
    pause
    exit /b 1
)

echo.
echo All started. Open in browser: http://localhost:8080/api/v1/user/ping
echo To stop: double-click stop-all.bat
echo This window closes in 5 seconds ...
timeout /t 5 >nul
