-- ============================================================
-- 智慧文旅平台 · M3 交易域建表（tour_order，8 张）
-- 可重复执行（IF NOT EXISTS）。状态值：
--   订单 status：0 待支付  1 已支付  2 已核销  3 已退款  4 已取消/超时关闭
--   支付 pay_status：0 待支付 1 已支付 2 已退款
--   票码 status：0 未核销 1 已核销 2 已作废
--   退款 status：0 待处理 1 已退款 2 已拒绝
-- 统一扩展：ext_json + 审计列（ADR-009）
-- ============================================================
USE tour_order;

CREATE TABLE IF NOT EXISTS t_order (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '订单主键',
  `order_no`      VARCHAR(40)  NOT NULL COMMENT '订单号（业务唯一，幂等键）',
  `user_id`       BIGINT       NOT NULL COMMENT '下单用户 id',
  `order_type`    VARCHAR(20)  NOT NULL DEFAULT 'TICKET' COMMENT 'TICKET 门票 / HOTEL 住宿 / FOOD 美食 / ROUTE 路线套餐',
  `biz_id`        BIGINT       DEFAULT NULL COMMENT '业务对象 id（票种/房型/套餐）',
  `biz_name`      VARCHAR(128) DEFAULT NULL COMMENT '业务对象名称快照',
  `scenic_id`     BIGINT       DEFAULT NULL COMMENT '景区 id（多景区隔离键，可空）',
  `total_amount`  DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '订单总价',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠金额',
  `pay_amount`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实付金额',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待支付 1 已支付 2 已核销 3 已退款 4 已取消',
  `pay_status`    TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待支付 1 已支付 2 已退款',
  `pay_time`      DATETIME     DEFAULT NULL COMMENT '支付时间',
  `expire_time`   DATETIME     DEFAULT NULL COMMENT '支付超时时间（超时自动关闭）',
  `coupon_id`     BIGINT       DEFAULT NULL COMMENT '使用的用户券 id',
  `remark`        VARCHAR(255) DEFAULT NULL COMMENT '用户备注',
  `contact_name`  VARCHAR(64)  DEFAULT NULL COMMENT '联系人',
  `contact_phone` VARCHAR(32)  DEFAULT NULL COMMENT '联系电话',
  `ext_json`      JSON         DEFAULT NULL COMMENT '扩展字段（出发日期、时段、晚数等）',
  `create_by`     BIGINT       DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`     BIGINT       DEFAULT NULL,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user` (`user_id`, `status`),
  KEY `idx_status_expire` (`status`, `expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

CREATE TABLE IF NOT EXISTS t_order_item (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `order_no`      VARCHAR(40)  NOT NULL COMMENT '所属订单号',
  `item_type`     VARCHAR(20)  NOT NULL DEFAULT 'TICKET' COMMENT 'TICKET/HOTEL/FOOD/ROUTE',
  `biz_id`        BIGINT       DEFAULT NULL COMMENT '票种/房型/套餐 id',
  `biz_name`      VARCHAR(128) DEFAULT NULL COMMENT '名称快照',
  `sku_id`        BIGINT       DEFAULT NULL COMMENT '规格 id',
  `use_date`      DATE         DEFAULT NULL COMMENT '使用日期（入住/出行）',
  `end_date`      DATE         DEFAULT NULL COMMENT '结束日期（住宿离店）',
  `slot`          VARCHAR(32)  DEFAULT 'ALL' COMMENT '时段编码',
  `slot_name`     VARCHAR(64)  DEFAULT NULL COMMENT '时段名称',
  `quantity`      INT          NOT NULL DEFAULT 1 COMMENT '数量（张/间/份）',
  `unit_price`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '单价',
  `subtotal`      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '小计',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细';

CREATE TABLE IF NOT EXISTS t_payment_flow (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `flow_no`       VARCHAR(48)  NOT NULL COMMENT '支付流水号',
  `order_no`      VARCHAR(40)  NOT NULL COMMENT '订单号',
  `user_id`       BIGINT       NOT NULL,
  `channel`       VARCHAR(20)  NOT NULL DEFAULT 'MOCK' COMMENT '支付渠道 MOCK/WECHAT/ALIPAY',
  `amount`        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '支付金额',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 成功 2 已退款 3 失败',
  `pay_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `transaction_id` VARCHAR(64) DEFAULT NULL COMMENT '第三方交易号',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_flow_no` (`flow_no`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付流水（模拟支付）';

CREATE TABLE IF NOT EXISTS t_ticket_code (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `code`          VARCHAR(64)  NOT NULL COMMENT '电子票码（核销用，唯一）',
  `order_no`      VARCHAR(40)  NOT NULL COMMENT '订单号',
  `order_item_id` BIGINT       DEFAULT NULL,
  `ticket_type_id` BIGINT      DEFAULT NULL COMMENT '票种 id',
  `ticket_name`   VARCHAR(128) DEFAULT NULL,
  `use_date`      DATE         DEFAULT NULL COMMENT '使用日期',
  `slot`          VARCHAR(32)  DEFAULT 'ALL',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未核销 1 已核销 2 已作废',
  `verify_time`   DATETIME     DEFAULT NULL,
  `verify_by`     VARCHAR(64)  DEFAULT NULL COMMENT '核销人（管理员用户名）',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='电子票核销码';

CREATE TABLE IF NOT EXISTS t_refund (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `refund_no`     VARCHAR(48)  NOT NULL COMMENT '退款单号',
  `order_no`      VARCHAR(40)  NOT NULL COMMENT '订单号',
  `user_id`       BIGINT       NOT NULL,
  `amount`        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '退款金额',
  `reason`        VARCHAR(255) DEFAULT NULL COMMENT '退款原因',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待处理 1 已退款 2 已拒绝',
  `audit_by`      VARCHAR(64)  DEFAULT NULL COMMENT '审核人',
  `audit_time`    DATETIME     DEFAULT NULL,
  `audit_remark`  VARCHAR(255) DEFAULT NULL,
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_refund_no` (`refund_no`),
  KEY `idx_order_no` (`order_no`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='退款申请';

CREATE TABLE IF NOT EXISTS t_queue_ticket (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `queue_no`      VARCHAR(16)  NOT NULL COMMENT '排队号（如 A001）',
  `scenic_id`     BIGINT       NOT NULL COMMENT '景区/项目 id',
  `spot_id`       BIGINT       DEFAULT NULL COMMENT '景点 id（可空）',
  `user_id`       BIGINT       NOT NULL,
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 等待 1 已叫号 2 已过号 3 已取消',
  `call_time`     DATETIME     DEFAULT NULL,
  `date_key`      DATE         NOT NULL COMMENT '排队日期',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_scenic_date` (`scenic_id`, `date_key`, `status`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='景区预约排队';

CREATE TABLE IF NOT EXISTS t_coupon_template (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `name`          VARCHAR(64)  NOT NULL COMMENT '券名称',
  `type`          VARCHAR(20)  NOT NULL DEFAULT 'FULL_REDUCE' COMMENT 'FULL_REDUCE 满减 / DISCOUNT 折扣 / CASH 立减',
  `face_value`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '面额（满减/立减）',
  `threshold`     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '满多少可用',
  `discount`      DECIMAL(5,2) DEFAULT NULL COMMENT '折扣（如 0.80）',
  `total_count`   INT          NOT NULL DEFAULT 0 COMMENT '发行总量',
  `received_count` INT         NOT NULL DEFAULT 0 COMMENT '已领数量',
  `valid_days`    INT          NOT NULL DEFAULT 7 COMMENT '领取后有效天数',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板';

CREATE TABLE IF NOT EXISTS t_user_coupon (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `template_id`   BIGINT       NOT NULL COMMENT '券模板 id',
  `user_id`       BIGINT       NOT NULL,
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未使用 1 已使用 2 已过期',
  `expire_time`   DATETIME     DEFAULT NULL COMMENT '过期时间',
  `used_time`     DATETIME     DEFAULT NULL,
  `order_no`      VARCHAR(40)  DEFAULT NULL COMMENT '使用的订单号',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user_status` (`user_id`, `status`),
  KEY `idx_template` (`template_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券';
