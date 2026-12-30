# 全停：8 个 Java 服务 + Nacos 容器 + Docker Desktop + Ollama + MySQL80 + Redis
# 用法（右键“使用 PowerShell 运行”或管理员终端）：powershell -ExecutionPolicy Bypass -File scripts\stop-all-full.ps1
$ErrorActionPreference = 'Continue'
$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)

if ($args -contains '-OnlyAdmin') {
    foreach ($n in @('MySQL80','Redis')) {
        $svc = Get-Service $n -ErrorAction SilentlyContinue
        if ($svc -and $svc.Status -ne 'Stopped') {
            try { Stop-Service $n -Force -ErrorAction Stop; Write-Host "  $n 已停止（管理员）" } catch { Write-Host "  $n 停止失败：$($_.Exception.Message)" }
        }
    }
    exit 0
}

Write-Host '[1/5] 停止 8 个 Java 服务 + Nacos 容器 ...'
& (Join-Path $PSScriptRoot 'stop-all.ps1') -WithNacos

Write-Host '[2/5] 退出 Docker Desktop ...'
$dd = Get-Process 'Docker Desktop' -ErrorAction SilentlyContinue
if ($dd) {
    $dcli = 'C:\Program Files\Docker\Docker\DockerCli.exe'
    if (Test-Path $dcli) { & $dcli -Shutdown 2>$null | Out-Null }
    Start-Sleep -Seconds 4
    Get-Process 'Docker Desktop' -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Write-Host '  Docker Desktop 已退出'
} else { Write-Host '  Docker Desktop 本来就没在运行' }

Write-Host '[3/5] 退出 Ollama ...'
$ol = Get-Process 'ollama' -ErrorAction SilentlyContinue
if ($ol) {
    Get-Process 'ollama' -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 2
    Write-Host '  Ollama 已退出'
} else { Write-Host '  Ollama 本来就没在运行' }

Write-Host '[4/5] 停止 MySQL80 / Redis 两个 Windows 服务 ...'
$needAdmin = @()
foreach ($n in @('MySQL80','Redis')) {
    $svc = Get-Service $n -ErrorAction SilentlyContinue
    if ($null -eq $svc) { Write-Host "  $n 不存在，跳过"; continue }
    if ($svc.Status -eq 'Stopped') { Write-Host "  $n 本来就已停止"; continue }
    if ($isAdmin) {
        try { Stop-Service $n -Force -ErrorAction Stop; Write-Host "  $n 已停止" }
        catch { Write-Host "  $n 停止失败：$($_.Exception.Message)" }
    } else {
        $needAdmin += $n
    }
}
if ($needAdmin.Count -gt 0) {
    Write-Host "  以下服务需要管理员权限：$($needAdmin -join ', ')，弹出 UAC，请点「是」..."
    try {
        $args2 = "-NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`" -OnlyAdmin"
        Start-Process -FilePath 'powershell.exe' -ArgumentList $args2 -Verb RunAs -Wait -ErrorAction Stop
    } catch {
        Write-Host "  未获得管理员权限（UAC 被取消？）。可右键「全停.bat」→ 以管理员身份运行。"
    }
}

Write-Host '[5/5] 结束 WSL 虚拟机以彻底释放 vmmemWSL 内存 ...'
$wsl = 'C:\Windows\System32\wsl.exe'
if (Test-Path $wsl) { & $wsl --shutdown 2>$null | Out-Null; Write-Host '  wsl --shutdown 已执行' }

Write-Host ''
Write-Host '全停完成。汇总：'
$java = @(Get-CimInstance Win32_Process -ErrorAction SilentlyContinue | Where-Object { $_.Name -in @('java.exe','javaw.exe') -and $_.CommandLine -like '*tour-platform*target*' })
Write-Host "  Java 服务进程：$($java.Count) 个"
$dp = @(Get-Process 'Docker Desktop' -ErrorAction SilentlyContinue)
Write-Host "  Docker Desktop 进程：$($dp.Count) 个"
$op = @(Get-Process 'ollama' -ErrorAction SilentlyContinue)
Write-Host "  Ollama 进程：$($op.Count) 个"
foreach ($n in @('MySQL80','Redis')) {
    $svc = Get-Service $n -ErrorAction SilentlyContinue
    Write-Host "  $n：$($svc.Status)"
}
Write-Host '（下次用桌面「一键启动.bat」即可恢复服务）'
