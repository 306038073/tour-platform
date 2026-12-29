@echo off
chcp 65001 >nul
title 智慧文旅平台 - 一键启动
cd /d "%~dp0"

echo ============================================
echo   智慧文旅平台 一键启动
echo   1. 检查 MySQL / Redis 服务
echo   2. 启动 Nacos（Docker 容器）
echo   3. 启动 8 个服务
echo ============================================
echo.

echo [1/3] 检查 MySQL80 和 Redis 服务 ...
sc query MySQL80 >nul 2>&1
if errorlevel 1 (
    echo   [警告] 没找到 MySQL80 服务，请确认 MySQL 已安装
) else (
    sc query MySQL80 | findstr /C:"RUNNING" >nul
    if errorlevel 1 (
        echo   MySQL80 未运行，尝试启动（可能需要管理员权限）...
        net start MySQL80 >nul 2>&1
    ) else (
        echo   MySQL80 运行中
    )
)
sc query Redis >nul 2>&1
if errorlevel 1 (
    echo   [提示] 没找到 Redis 服务（当前阶段不需要它）
) else (
    sc query Redis | findstr /C:"RUNNING" >nul
    if errorlevel 1 (
        echo   Redis 未运行，尝试启动 ...
        net start Redis >nul 2>&1
    ) else (
        echo   Redis 运行中
    )
)

echo.
echo [2/3] 启动 Nacos ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-nacos.ps1"
if errorlevel 1 (
    echo   [错误] Nacos 启动失败，按任意键退出
    pause
    exit /b 1
)

echo.
echo [3/3] 启动 8 个后端服务 ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-all.ps1"
if errorlevel 1 (
    echo   [错误] 服务启动脚本失败，按任意键退出
    pause
    exit /b 1
)

echo.
echo 全部启动了！浏览器打开: http://localhost:8080/api/v1/user/ping
echo 停止请双击: 一键停止.bat
echo 本窗口 5 秒后自动关闭 ...
timeout /t 5 >nul
