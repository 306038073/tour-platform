-- ============================================================
-- M1 用户域建表（tour_user 库） + 管理端账号（tour_admin 库）
-- 约定（ADR-009 可扩展性优先）：
--   * 所有表带 id / create_time / update_time / deleted（软删 0=正常 1=删除）
--   * 预留 ext_json（JSON 文本）放后期零散扩展字段，避免动不动 ALTER TABLE
--   * 时间列用 DATETIME，逻辑删除用 TINYINT
--   * 可重复执行：CREATE TABLE IF NOT EXISTS
-- 执行：mysql -utour -pTour@2026 < sql/02-user.sql
-- ============================================================

USE tour_user;

-- ------------------------------------------------------------
-- t_user：用户账号（登录凭据 + 基础身份）
-- 存：手机号/用户名、加密密码、昵称、头像、状态、最近登录时间
-- 登录方式是“手机号+密码”或“用户名+密码”；微信 openid 先留字段
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_user (
    id               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username         VARCHAR(50)  NOT NULL                COMMENT '用户名（登录用，唯一）',
    phone            VARCHAR(20)  DEFAULT NULL            COMMENT '手机号（可空；微信登录用户可能没有）',
    password         VARCHAR(100) DEFAULT NULL            COMMENT '密码（BCrypt 加密，绝不明文）',
    nickname         VARCHAR(50)  DEFAULT NULL            COMMENT '昵称',
    avatar           VARCHAR(255) DEFAULT NULL            COMMENT '头像URL',
    gender           TINYINT      NOT NULL DEFAULT 0      COMMENT '性别 0未知 1男 2女',
    status           TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1正常 0禁用',
    wx_openid        VARCHAR(64)  DEFAULT NULL            COMMENT '微信小程序 openid（M1 预留）',
    last_login_time  DATETIME     DEFAULT NULL            COMMENT '最近登录时间',
    ext_json         JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted          TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_phone (phone),
    KEY idx_wx_openid (wx_openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户账号';

-- ------------------------------------------------------------
-- t_user_profile：用户资料与旅行偏好（1 用户 1 行，供 AI 个性化推荐用）
-- 存：真实姓名、生日、常住城市、偏好标签(JSON数组如["历史","美食"])、预算区间
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_user_profile (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT       NOT NULL                COMMENT '用户ID（t_user.id）',
    real_name     VARCHAR(50)  DEFAULT NULL            COMMENT '真实姓名',
    birthday      DATE         DEFAULT NULL            COMMENT '生日',
    city          VARCHAR(50)  DEFAULT NULL            COMMENT '常驻城市',
    travel_style  VARCHAR(50)  DEFAULT NULL            COMMENT '旅行风格（穷游/舒适/深度）',
    tags          JSON         DEFAULT NULL            COMMENT '偏好标签 JSON 数组，如 ["历史","美食","亲子"]',
    budget_min    DECIMAL(10,2) DEFAULT NULL           COMMENT '人均预算下限',
    budget_max    DECIMAL(10,2) DEFAULT NULL           COMMENT '人均预算上限',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户资料与旅行偏好';

-- ------------------------------------------------------------
-- t_user_favorite：用户收藏（通用收藏，任何实体都能收藏：景点/游记/攻略/酒店）
-- 存：用户 + 收藏类型 + 目标ID；同一用户同一目标只收藏一次
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_user_favorite (
    id           BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT      NOT NULL                COMMENT '用户ID',
    target_type  VARCHAR(30) NOT NULL                COMMENT '收藏类型：spot景点/guide攻略/note游记/homestay民宿/pack团购',
    target_id    BIGINT      NOT NULL                COMMENT '目标ID',
    ext_json     JSON        DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',
    update_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT     NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_target (user_id, target_type, target_id),
    KEY idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户收藏';

-- ------------------------------------------------------------
-- t_point_log：积分流水（每加/减一次积分记一条，可追溯）
-- 存：用户、变动值(正负)、变动原因、变动后余额、关联业务单号
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_point_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT       NOT NULL                COMMENT '用户ID',
    change_value INT          NOT NULL                COMMENT '积分变动值（正=加，负=减）',
    balance_after INT         NOT NULL                COMMENT '变动后余额',
    reason       VARCHAR(50)  NOT NULL                COMMENT '原因：ORDER_CONSUME/REVIEW/EXCHANGE/ADMIN',
    biz_no       VARCHAR(64)  DEFAULT NULL            COMMENT '关联业务单号（订单号等）',
    remark       VARCHAR(255) DEFAULT NULL            COMMENT '备注',
    ext_json     JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted      TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_user_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='积分流水';

-- ------------------------------------------------------------
-- t_user_member：会员信息（1 用户 1 行，存等级与积分余额）
-- 等级：1普通 2银卡 3金卡 4黑金；积分余额=累计获得-已兑换
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_user_member (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT       NOT NULL                COMMENT '用户ID',
    level         TINYINT      NOT NULL DEFAULT 1      COMMENT '会员等级 1普通 2银卡 3金卡 4黑金',
    points        INT          NOT NULL DEFAULT 0      COMMENT '当前积分余额',
    total_points  INT          NOT NULL DEFAULT 0      COMMENT '累计获得积分',
    growth_value  INT          NOT NULL DEFAULT 0      COMMENT '成长值（决定等级）',
    expire_time   DATETIME     DEFAULT NULL            COMMENT '等级到期时间（可空=永久）',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户会员与积分余额';

-- ------------------------------------------------------------
-- t_user_address：用户收货/联系地址（寄票、伴手礼、酒店预订联系用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_user_address (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT       NOT NULL                COMMENT '用户ID',
    receiver      VARCHAR(50)  NOT NULL                COMMENT '收货人',
    phone         VARCHAR(20)  NOT NULL                COMMENT '联系电话',
    province      VARCHAR(50)  DEFAULT NULL            COMMENT '省',
    city          VARCHAR(50)  DEFAULT NULL            COMMENT '市',
    district      VARCHAR(50)  DEFAULT NULL            COMMENT '区县',
    detail        VARCHAR(255) NOT NULL                COMMENT '详细地址',
    is_default    TINYINT      NOT NULL DEFAULT 0      COMMENT '是否默认 1是 0否',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户收货地址';

-- ------------------------------------------------------------
-- t_admin_user：管理员账号（放 tour_admin 库；管理端网页登录用）
-- 存：管理员账号、加密密码、角色、可管理景区范围（空=全部）
-- 角色：SUPER_ADMIN 超级管理员 / SCENIC_ADMIN 景区管理员 / OPERATOR 运营
-- ------------------------------------------------------------
USE tour_admin;

CREATE TABLE IF NOT EXISTS t_admin_user (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
    username       VARCHAR(50)  NOT NULL                COMMENT '管理员账号',
    password       VARCHAR(100) NOT NULL                COMMENT '密码（BCrypt 加密）',
    real_name      VARCHAR(50)  DEFAULT NULL            COMMENT '真实姓名',
    role           VARCHAR(30)  NOT NULL DEFAULT 'OPERATOR' COMMENT '角色 SUPER_ADMIN/SCENIC_ADMIN/OPERATOR',
    scenic_ids     VARCHAR(1000) DEFAULT NULL           COMMENT '可管理景区ID列表，逗号分隔；空=全部（ADR-004 隔离）',
    status         TINYINT      NOT NULL DEFAULT 1      COMMENT '状态 1正常 0禁用',
    last_login_time DATETIME    DEFAULT NULL            COMMENT '最近登录时间',
    ext_json       JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted        TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='管理员账号';
