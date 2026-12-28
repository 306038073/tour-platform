-- 开发账号：为智慧文旅平台创建专用数据库账号（密码可自行修改）
-- 执行：mysql -uroot -p < scripts/init-db.sql
CREATE USER IF NOT EXISTS 'tour'@'%' IDENTIFIED BY 'Tour@2026';
CREATE USER IF NOT EXISTS 'tour'@'localhost' IDENTIFIED BY 'Tour@2026';
GRANT ALL PRIVILEGES ON tour_*.* TO 'tour'@'%';
GRANT ALL PRIVILEGES ON tour_*.* TO 'tour'@'localhost';
FLUSH PRIVILEGES;
