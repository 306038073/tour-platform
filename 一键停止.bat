@echo off
chcp 65001 >nul
title 智慧文旅平台 - 一键停止
cd /d "%~dp0"

echo ============================================
echo   智慧文旅平台 一键停止
echo ============================================
echo.

echo [1/2] 停止 8 个后端服务 ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-all.ps1"

echo.
echo [2/2] 停止 Nacos 容器 ...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-all.ps1" -WithNacos

echo.
echo 已全部停止。MySQL / Redis 是 Windows 服务，如需停止请看 README。
echo 本窗口 5 秒后自动关闭 ...
timeout /t 5 >nul
