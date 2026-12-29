-- 智慧文旅：开发账号（首次由 root 执行）
-- 执行：mysql -uroot -p < scripts/init-db.sql
CREATE USER IF NOT EXISTS 'tour'@'%' IDENTIFIED BY 'Tour@2026';
CREATE USER IF NOT EXISTS 'tour'@'localhost' IDENTIFIED BY 'Tour@2026';
GRANT ALL PRIVILEGES ON `tour\_%`.* TO 'tour'@'%';
GRANT ALL PRIVILEGES ON `tour\_%`.* TO 'tour'@'localhost';
FLUSH PRIVILEGES;
