# 停止所有由 start-all 启动的 Java 服务
Get-Process java -ErrorAction SilentlyContinue | Where-Object { $_.Path -like '*jdk-17*' } | ForEach-Object {
  Write-Host "stop java pid=$($_.Id)"
  Stop-Process -Id $_.Id -Force
}
