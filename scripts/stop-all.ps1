# 停止所有由 start-all 启动的 Java 服务；加 -WithNacos 时同时停掉 Nacos 容器
# 用法：powershell -ExecutionPolicy Bypass -File scripts\stop-all.ps1 [-WithNacos]
param([switch]$WithNacos)

# 按命令行里的 tour-platform\...\target\ 来认（不按 java.exe 路径，PATH 上的 java 可能是 JDK 23 的包装）
$svcs = Get-CimInstance Win32_Process | Where-Object { $_.CommandLine -like '*tour-platform*target*' -or ($_.CommandLine -like '*tour-*-1.0.0-SNAPSHOT.jar*' -and $_.Name -in @('java.exe','javaw.exe')) }
if ($svcs) {
    foreach ($p in $svcs) {
        Write-Host "stop java pid=$($p.ProcessId)"
        Stop-Process -Id $p.ProcessId -Force -ErrorAction SilentlyContinue
    }
} else {
    Write-Host '[stop] 没有在运行的 tour-platform Java 服务'
}

if ($WithNacos) {
    docker stop tour-nacos *> $null
    Write-Host '[nacos] 已停止容器 tour-nacos'
}
