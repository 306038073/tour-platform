# 停止所有由 start-all 启动的 Java 服务；加 -WithNacos 时同时停掉 Nacos 容器
# 用法：powershell -ExecutionPolicy Bypass -File scripts\stop-all.ps1 [-WithNacos]
param([switch]$WithNacos)
Get-Process java -ErrorAction SilentlyContinue | Where-Object { $_.Path -like '*jdk-17*' -or $_.Path -like '*jdk-17.0.*' } | ForEach-Object {
  Write-Host "stop java pid=$($_.Id)"
  Stop-Process -Id $_.Id -Force
}
if ($WithNacos) {
  docker stop tour-nacos *> $null
  Write-Host '[nacos] 已停止容器 tour-nacos'
}
