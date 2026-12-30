-- ============================================================
-- 智慧文旅平台 · M5 营销域建表（tour_marketing，6 张）
-- 说明：优惠券模板/用户券在 M3 已落在 tour_order（t_coupon_template/t_user_coupon），这里不重复建；
--       本域做 营销活动 + 秒杀商品 + 拼团活动/团 + 活动页配置。
-- 可重复执行（IF NOT EXISTS）。
-- ============================================================
USE tour_marketing;

CREATE TABLE IF NOT EXISTS t_promotion (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '促销活动（满减/立减/折扣）',
  `name`          VARCHAR(64)  NOT NULL COMMENT '活动名称',
  `type`          VARCHAR(20)  NOT NULL DEFAULT 'FULL_REDUCE' COMMENT 'FULL_REDUCE 满减 / CASH 立减 / DISCOUNT 折扣',
  `threshold`     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '满多少可用',
  `face_value`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '减免/立减金额',
  `discount`      DECIMAL(5,2) DEFAULT NULL COMMENT '折扣（0.85=85折）',
  `order_types`   VARCHAR(64)  DEFAULT 'TICKET' COMMENT '适用订单类型，逗号分隔（TICKET,HOTEL,FOOD）',
  `start_time`    DATETIME     NOT NULL COMMENT '开始时间',
  `end_time`      DATETIME     NOT NULL COMMENT '结束时间',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_time` (`start_time`, `end_time`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='促销活动（满减/立减/折扣）';

CREATE TABLE IF NOT EXISTS t_seckill (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '秒杀活动',
  `name`          VARCHAR(64)  NOT NULL COMMENT '活动名称',
  `ticket_type_id` BIGINT      NOT NULL COMMENT '秒杀票种 id（tour_resource.t_ticket_type）',
  `seckill_price` DECIMAL(10,2) NOT NULL COMMENT '秒杀价',
  `total_stock`   INT          NOT NULL COMMENT '秒杀库存',
  `sold`          INT          NOT NULL DEFAULT 0 COMMENT '已抢数量',
  `per_user`      INT          NOT NULL DEFAULT 1 COMMENT '每人限购',
  `start_time`    DATETIME     NOT NULL COMMENT '开始时间',
  `end_time`      DATETIME     NOT NULL COMMENT '结束时间',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_time` (`start_time`, `end_time`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='限时秒杀';

CREATE TABLE IF NOT EXISTS t_groupbuy (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '拼团活动',
  `name`          VARCHAR(64)  NOT NULL COMMENT '团名称',
  `ticket_type_id` BIGINT      NOT NULL COMMENT '拼团票种 id',
  `group_price`   DECIMAL(10,2) NOT NULL COMMENT '拼团价',
  `group_size`    INT          NOT NULL DEFAULT 2 COMMENT '成团人数',
  `valid_minutes` INT          NOT NULL DEFAULT 30 COMMENT '开团后多久未成团自动失败（分钟）',
  `total_stock`   INT          NOT NULL DEFAULT 100 COMMENT '总库存（团数×人数）',
  `sold`          INT          NOT NULL DEFAULT 0 COMMENT '已占用库存',
  `start_time`    DATETIME     NOT NULL,
  `end_time`      DATETIME     NOT NULL,
  `status`        TINYINT      NOT NULL DEFAULT 1,
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼团活动';

CREATE TABLE IF NOT EXISTS t_groupbuy_team (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '拼团团实例',
  `groupbuy_id`   BIGINT       NOT NULL COMMENT '拼团活动 id',
  `leader_user_id` BIGINT      NOT NULL COMMENT '团长用户',
  `group_size`    INT          NOT NULL COMMENT '需要人数',
  `joined_count`  INT          NOT NULL DEFAULT 1 COMMENT '已参团人数',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 拼团中 1 已成团 2 已失败',
  `expire_time`   DATETIME     NOT NULL COMMENT '成团截止时间',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_groupbuy` (`groupbuy_id`, `status`),
  KEY `idx_expire` (`status`, `expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼团实例（团）';

CREATE TABLE IF NOT EXISTS t_groupbuy_member (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `team_id`       BIGINT       NOT NULL,
  `user_id`       BIGINT       NOT NULL,
  `order_no`      VARCHAR(40)  DEFAULT NULL COMMENT '关联订单号（模拟支付后生成）',
  `role`          VARCHAR(10)  NOT NULL DEFAULT 'MEMBER' COMMENT 'LEADER / MEMBER',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_team` (`team_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拼团成员';

CREATE TABLE IF NOT EXISTS t_activity_banner (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '首页活动位/运营内容',
  `title`         VARCHAR(64)  NOT NULL COMMENT '标题',
  `subtitle`      VARCHAR(128) DEFAULT NULL COMMENT '副标题',
  `image_url`     VARCHAR(512) DEFAULT NULL COMMENT '图片',
  `link_url`      VARCHAR(512) DEFAULT NULL COMMENT '跳转链接（小程序页面/高德链接）',
  `position`      VARCHAR(20)  NOT NULL DEFAULT 'HOME' COMMENT 'HOME 首页 / SCENIC 景区页',
  `sort`          INT          NOT NULL DEFAULT 0,
  `start_time`    DATETIME     DEFAULT NULL,
  `end_time`      DATETIME     DEFAULT NULL,
  `status`        TINYINT      NOT NULL DEFAULT 1,
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动位/运营内容（首页可配置卡片）';
