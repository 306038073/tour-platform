# 数据库初始化

| 步骤 | 命令 |
|---|---|
| 1. 建库 | `mysql -uroot -p < sql/01-schema-init.sql` |
| 2. 建专用账号 | `mysql -uroot -p < scripts/init-db.sql` |
| 3. 用户域表（M1） | `mysql -utour -pTour@2026 < sql/02-user.sql` |
| 4. 用新账号验证 | `mysql -utour -pTour@2026 -e "show databases;"` |

> 账号 `tour / Tour@2026` 只用于本地开发，部署到服务器时请改为强密码并通过环境变量注入。
