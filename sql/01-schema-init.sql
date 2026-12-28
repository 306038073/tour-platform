-- ============================================================
-- 智慧文旅平台 · M0 数据库初始化脚本（按业务域分库）
-- 目标：6 个业务库先建出来，表在 M1 之后按模块逐步补齐
-- 可在 MySQL 8.0 中重复执行（IF NOT EXISTS）
-- 执行：mysql -uroot -p < sql/01-schema-init.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS tour_user      DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_resource  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_lodging   DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_order     DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_content   DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_marketing DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_ai        DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS tour_admin     DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- 建表从 M1 开始，各域表结构见 docs/数据库设计.md
