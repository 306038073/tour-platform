-- ============================================================
-- M1 管理端初始化：默认超级管理员账号
-- 账号：admin    密码：Admin@123（BCrypt 加密存库）
-- ⚠ 仅本地开发用；部署/答辩前请用管理员改密接口或重新生成 BCrypt 哈希替换
-- 生成哈希：Spring BCryptPasswordEncoder.encode("你的密码")
-- 可重复执行：已存在同名管理员时不会覆盖（INSERT IGNORE）
-- 执行：mysql -utour -pTour@2026 < sql/03-admin-init.sql
-- ============================================================
USE tour_admin;

INSERT IGNORE INTO t_admin_user (username, password, real_name, role, scenic_ids, status, deleted)
VALUES ('admin', '$2a$10$AlQrIIKLYGk1c4XQo9Ds2uyicbRnrw5ZtvhizWyu8RllA3V0BfXf2', '超级管理员', 'SUPER_ADMIN', NULL, 1, 0);

SELECT id, username, real_name, role, status FROM t_admin_user;
