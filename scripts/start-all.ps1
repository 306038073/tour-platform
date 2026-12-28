# 一键启动全部后端服务（开发用）：先打包，再按端口依次启动
# 用法：在仓库根目录执行  powershell -ExecutionPolicy Bypass -File scripts\start-all.ps1
$root = Split-Path -Parent $PSScriptRoot
$java = (Get-Command java).Source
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
$logDir = Join-Path $root 'logs'
New-Item -ItemType Directory -Force -Path $logDir | Out-Null
foreach ($m in $modules) {
  $jar = Join-Path $root $m.jar
  if (-not (Test-Path $jar)) { Write-Host "[skip] $($m.name) 未打包"; continue }
  Start-Process -FilePath $java -ArgumentList '-Xmx384m','-jar',$jar -WindowStyle Minimized -RedirectStandardOutput (Join-Path $logDir ($m.name + '.out.log')) -RedirectStandardError (Join-Path $logDir ($m.name + '.err.log'))
  Write-Host "[start] $($m.name)"
}
Write-Host "已启动，日志在 $logDir"
Write-Host "网关入口: http://localhost:8080  验证: curl http://localhost:8080/api/v1/user/ping"
