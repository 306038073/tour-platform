# 启动 Nacos 服务端（Docker 单机模式，开发用）
# 用法：在仓库根目录执行  powershell -ExecutionPolicy Bypass -File scripts\start-nacos.ps1
# 说明：本机 8848 落在 Windows 保留端口段，Docker 无法绑定，故宿主用 18848/19848
#       映射到容器内 8848/9848（gRPC 端口固定为 主端口+1000）。项目里 NACOS_ADDR 默认值已同步为 127.0.0.1:18848。
$name = 'tour-nacos'
$image = 'docker.m.daocloud.io/nacos/nacos-server:v2.4.3'
$dataDir = Join-Path (Split-Path -Parent $PSScriptRoot) '..\_ops\nacos-data'

# Docker Desktop 没起就拉起来
$dockerOk = $false
try { docker info *> $null; $dockerOk = ($LASTEXITCODE -eq 0) } catch {}
if (-not $dockerOk) {
    Write-Host '[nacos] Docker 未运行，正在启动 Docker Desktop ...'
    Start-Process -FilePath 'C:\Program Files\Docker\Docker\Docker Desktop.exe'
    for ($i = 0; $i -lt 30; $i++) {
        Start-Sleep -Seconds 3
        try { docker info *> $null; if ($LASTEXITCODE -eq 0) { $dockerOk = $true; break } } catch {}
    }
    if (-not $dockerOk) { Write-Host '[nacos] Docker Desktop 启动失败，请手动启动后重试'; exit 1 }
}

$running = (docker ps --filter "name=^/$name$" --format '{{.Names}}') 2>$null
if ($running -eq $name) {
    Write-Host "[nacos] 已在运行：$name"
} else {
    docker rm -f $name *> $null 2>&1
    New-Item -ItemType Directory -Force -Path $dataDir | Out-Null
    docker run -d --name $name `
        -p 18848:8848 -p 19848:9848 `
        -e MODE=standalone `
        -e JVM_XMS=256m -e JVM_XMX=512m -e JVM_XMN=128m `
        -v "${dataDir}:/home/nacos/data" `
        $image *> $null
    Write-Host "[nacos] 容器已启动：$name"
}

# 等待就绪
$ok = $false
for ($i = 0; $i -lt 30; $i++) {
    try {
        $r = Invoke-WebRequest -Uri 'http://127.0.0.1:18848/nacos/v1/console/health/readiness' -TimeoutSec 3 -UseBasicParsing
        if ($r.StatusCode -eq 200) { $ok = $true; break }
    } catch {}
    Start-Sleep -Seconds 3
}
if ($ok) {
    Write-Host '[nacos] 就绪：http://127.0.0.1:18848/nacos  控制台账号 nacos / nacos（首次登录后请改密码）'
} else {
    Write-Host '[nacos] 等待就绪超时，请执行 docker logs tour-nacos 查看'
    exit 1
}
