# 全开：MySQL80 + Redis + Docker Desktop + Nacos + Ollama + 8 个 Java 服务
# 用法：powershell -ExecutionPolicy Bypass -File scripts\start-all-full.ps1
$ErrorActionPreference = 'Continue'
$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
$root = Split-Path -Parent $PSScriptRoot

Write-Host '[1/5] 启动 MySQL80 / Redis 两个 Windows 服务 ...'
foreach ($n in @('MySQL80','Redis')) {
    $svc = Get-Service $n -ErrorAction SilentlyContinue
    if ($null -eq $svc) { Write-Host "  $n 不存在，跳过"; continue }
    if ($svc.Status -eq 'Running') { Write-Host "  $n 已经在运行"; continue }
    try { Start-Service $n -ErrorAction Stop; Write-Host "  $n 已启动" }
    catch {
        Write-Host "  $n 启动失败：$($_.Exception.Message)"
        if (-not $isAdmin) {
            try {
                Start-Process -FilePath 'powershell.exe' -ArgumentList "-NoProfile -Command `"Start-Service $n -ErrorAction SilentlyContinue`"" -Verb RunAs -Wait -ErrorAction Stop
                Write-Host "  $n 已通过管理员权限启动"
            } catch { Write-Host "  $n 需要管理员权限：请右键脚本「以管理员身份运行」" }
        }
    }
}

Write-Host '[2/5] 启动 Docker Desktop ...'
$dd = Get-Process 'Docker Desktop' -ErrorAction SilentlyContinue
if (-not $dd) {
    $exe = 'C:\Program Files\Docker\Docker\Docker Desktop.exe'
    if (Test-Path $exe) { Start-Process -FilePath $exe; Write-Host '  已拉起 Docker Desktop，等待引擎就绪 ...' }
    else { Write-Host '  找不到 Docker Desktop.exe' }
}
for ($i = 0; $i -lt 60; $i++) {
    $ok = $false
    try { & docker info *> $null; if ($LASTEXITCODE -eq 0) { $ok = $true } } catch {}
    if ($ok) { break }
    Start-Sleep -Seconds 2
}
Write-Host '  Docker 引擎就绪（或等待超时，继续尝试 Nacos）'

Write-Host '[3/5] 启动 Ollama（若未运行）...'
$ol = Get-Process 'ollama' -ErrorAction SilentlyContinue
if (-not $ol) {
    $oe = 'D:\AI\ollama\ollama.exe'
    if (Test-Path $oe) { Start-Process -FilePath $oe -ArgumentList 'serve' -WindowStyle Hidden; Start-Sleep -Seconds 4; Write-Host '  Ollama 已启动' }
    else { Write-Host '  找不到 D:\AI\ollama\ollama.exe，跳过' }
} else { Write-Host '  Ollama 已在运行' }

Write-Host '[4/5] 启动 Nacos + 8 个 Java 服务 ...'
& (Join-Path $PSScriptRoot 'start-all.ps1')

Write-Host '[5/5] 就绪检查 ...'
Start-Sleep -Seconds 3
$code = ''
try { $r = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/v1/user/ping' -TimeoutSec 4 -UseBasicParsing; $code = [string]$r.StatusCode } catch { $code = '未就绪' }
Write-Host "  网关 8080 -> $code（如未就绪请等几十秒再看日志）"
Write-Host '全开完成。门户：http://localhost:8080/'
