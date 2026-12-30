-- ============================================================
-- 站内信（M4 内容审核通知用；属于用户域，放 tour_user）
-- 可重复执行（IF NOT EXISTS）。
-- ============================================================
USE tour_user;

CREATE TABLE IF NOT EXISTS t_user_notify (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT       NOT NULL COMMENT '接收人',
  `title`         VARCHAR(128) NOT NULL COMMENT '标题',
  `content`       VARCHAR(1000) DEFAULT NULL COMMENT '内容',
  `type`          VARCHAR(32)  NOT NULL DEFAULT 'SYSTEM' COMMENT 'SYSTEM 系统 / CONTENT 内容审核 / ORDER 订单',
  `is_read`       TINYINT      NOT NULL DEFAULT 0 COMMENT '0 未读 1 已读',
  `read_time`     DATETIME     DEFAULT NULL,
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user_read` (`user_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内信/消息通知';
