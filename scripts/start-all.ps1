# 一键启动全部后端服务（开发用）：先拉起 Nacos，再按端口依次启动 8 个服务
# 用法：在仓库根目录执行  powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1
# 前置：已用 JDK 17 打包（mvn -DskipTests package）。若 jar 不存在，本脚本会先执行 mvn 打包。
$root = Split-Path -Parent $PSScriptRoot
$javaHome = 'C:\Users\wzc\Tools\JDK\jdk-17.0.21.1+2'; $java = (Join-Path $javaHome 'bin\javaw.exe'); if (-not (Test-Path $java)) { $java = (Get-Command javaw -ErrorAction SilentlyContinue).Source }
# 0) 把"用户级环境变量"导入当前进程：Start-Process 只继承当前进程环境，
#    而新开的 PowerShell 不会自动加载 User 级变量（AMAP_KEY / WX_APP_ID / WX_APP_SECRET / QWEN_* 都在用户级），
#    不导入会导致 AI 拿不到高德 Key、微信登录拿不到凭证。
foreach ($scope in @('User','Machine')) {
  $vars = [Environment]::GetEnvironmentVariables($scope)
  foreach ($k in $vars.Keys) {
    if (-not [Environment]::GetEnvironmentVariable($k, 'Process')) {
      [Environment]::SetEnvironmentVariable($k, [string]$vars[$k], 'Process')
    }
  }
}


# 1) 先确保 Nacos 就绪（NACOS_ADDR 默认 127.0.0.1:18848）
$nacosAddr = if ($env:NACOS_ADDR) { $env:NACOS_ADDR } else { '127.0.0.1:18848' }
$nacosHost = $nacosAddr.Split(':')[0]; $nacosPort = $nacosAddr.Split(':')[1]
$nacosUp = $false
try {
    $r = Invoke-WebRequest -Uri "http://${nacosHost}:${nacosPort}/nacos/v1/console/health/readiness" -TimeoutSec 3 -UseBasicParsing
    $nacosUp = ($r.StatusCode -eq 200)
} catch {}
if (-not $nacosUp) {
    Write-Host "[nacos] 未运行，调用 scripts\start-nacos.ps1 拉起 ..."
    & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot 'start-nacos.ps1')
    if ($LASTEXITCODE -ne 0) { Write-Host '[nacos] 启动失败，终止'; exit 1 }
} else {
    Write-Host "[nacos] 已就绪 $nacosAddr"
}

$modules = @(
  @{ name='tour-gateway';  jar='tour-gateway\target\tour-gateway-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-user';     jar='tour-user\target\tour-user-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-resource'; jar='tour-resource\target\tour-resource-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-lodging';  jar='tour-lodging\target\tour-lodging-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-order';    jar='tour-order\target\tour-order-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-content';  jar='tour-content\target\tour-content-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-marketing';jar='tour-marketing\target\tour-marketing-1.0.0-SNAPSHOT.jar' },
  @{ name='tour-ai';       jar='tour-ai\target\tour-ai-1.0.0-SNAPSHOT.jar' }
)

# 2) 缺 jar 就先打包
$missing = $modules | Where-Object { -not (Test-Path (Join-Path $root $_.jar)) }
if ($missing) {
    Write-Host "[build] 缺少 jar（$($missing.name -join ', ')），执行 mvn -DskipTests package ..."
    Push-Location $root
    & mvn -q -DskipTests package
    Pop-Location
}

# 3) 启动
$logDir = Join-Path $root 'logs'
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
foreach ($m in $modules) {
  $jar = Join-Path $root $m.jar
  if (-not (Test-Path $jar)) { Write-Host "[skip] $($m.name) 未打包"; continue }
  Start-Process -FilePath $java -ArgumentList '-Xmx384m','-jar',$jar -WindowStyle Hidden
  Write-Host "[start] $($m.name)"
}
Write-Host "已启动（后台静默运行，不弹黑窗）"
Write-Host "网关入口: http://localhost:8080  验证: curl http://localhost:8080/api/v1/user/ping"
Write-Host "Nacos 控制台: http://localhost:18848/nacos  （账号 nacos / nacos）"
