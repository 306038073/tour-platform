# 检查 MySQL root 密码是否正确（不保存密码、不打印密码）
# 用法：在任意 PowerShell 窗口里执行本文件；或创建快捷方式
$OutputEncoding = [Console]::OutputEncoding = [Text.Encoding]::UTF8
$mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
Write-Host ""
Write-Host "  正在连接本机 MySQL 8.0 (localhost:3306) ..."
Write-Host ""
$pw = Read-Host "  请输入 root 密码（输入时不显示，输完按回车）"
$out = & $mysql -uroot "-p$pw" -e "select 'PASSWORD_OK' as result;" 2>&1
if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "  [结果] 密码正确，登录成功！"
    $out | ForEach-Object { Write-Host "  $_" }
} else {
    Write-Host ""
    Write-Host "  [结果] 密码不对，或该账号无权限。"
    $out | ForEach-Object { Write-Host "  $_" }
    Write-Host ""
    Write-Host "  如果忘记密码，看 F:\DSHworkworkspace\_ops\重置MySQL密码说明.md"
}
Write-Host ""
