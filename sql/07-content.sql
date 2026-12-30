-- ============================================================
-- 智慧文旅平台 · M4 内容社区建表（tour_content，7 张）
-- 设计：游记/攻略共用 t_travel_note（type='NOTE' 游记 / 'GUIDE' 攻略）；
--       评价 t_review（针对景区/景点/美食/住宿，业务对象通用 target_type+target_id）；
--       审核 t_content_audit 记录每次送审/驳回/通过；敏感词 t_sensitive_word。
-- 状态约定（内容类统一）：0 待审核 1 已通过(展示) 2 已驳回 3 已下线
-- 可重复执行（IF NOT EXISTS）。
-- ============================================================
USE tour_content;

CREATE TABLE IF NOT EXISTS t_travel_note (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `type`          VARCHAR(16)  NOT NULL DEFAULT 'NOTE' COMMENT 'NOTE 游记 / GUIDE 攻略',
  `user_id`       BIGINT       NOT NULL COMMENT '作者',
  `title`         VARCHAR(128) NOT NULL COMMENT '标题',
  `cover_url`     VARCHAR(512) DEFAULT NULL COMMENT '封面图',
  `summary`       VARCHAR(255) DEFAULT NULL COMMENT '摘要',
  `content`       LONGTEXT     NOT NULL COMMENT '正文（Markdown）',
  `images`        JSON         DEFAULT NULL COMMENT '图片列表',
  `scenic_id`     BIGINT       DEFAULT NULL COMMENT '关联景区（可空）',
  `spot_id`       BIGINT       DEFAULT NULL COMMENT '关联景点（可空）',
  `tags`          VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔（历史,美食）',
  `days`          INT          DEFAULT NULL COMMENT '行程天数（攻略用）',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待审核 1 已通过 2 已驳回 3 已下线',
  `reject_reason` VARCHAR(255) DEFAULT NULL COMMENT '驳回原因',
  `view_count`    INT          NOT NULL DEFAULT 0 COMMENT '浏览数',
  `like_count`    INT          NOT NULL DEFAULT 0 COMMENT '点赞数',
  `favorite_count` INT         NOT NULL DEFAULT 0 COMMENT '收藏数',
  `comment_count` INT          NOT NULL DEFAULT 0 COMMENT '评论数',
  `ext_json`      JSON         DEFAULT NULL,
  `create_by`     BIGINT       DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_by`     BIGINT       DEFAULT NULL,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_status_time` (`status`, `create_time`),
  KEY `idx_user` (`user_id`),
  KEY `idx_scenic` (`scenic_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游记/攻略';

CREATE TABLE IF NOT EXISTS t_comment (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `target_type`   VARCHAR(16)  NOT NULL COMMENT 'NOTE 游记 / REVIEW 评价 / SCENIC 景区...',
  `target_id`     BIGINT       NOT NULL COMMENT '对象 id',
  `user_id`       BIGINT       NOT NULL COMMENT '评论人',
  `parent_id`     BIGINT       DEFAULT NULL COMMENT '回复的评论 id（楼层）',
  `content`       VARCHAR(1000) NOT NULL COMMENT '评论内容',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 0 待审核 3 已隐藏',
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论（通用）';

CREATE TABLE IF NOT EXISTS t_review (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT       NOT NULL COMMENT '评价人',
  `target_type`   VARCHAR(16)  NOT NULL DEFAULT 'SCENIC' COMMENT 'SCENIC 景区 / SPOT 景点 / FOOD 美食 / LODGING 住宿',
  `target_id`     BIGINT       NOT NULL COMMENT '对象 id',
  `order_no`      VARCHAR(40)  DEFAULT NULL COMMENT '关联订单号（晒单）',
  `rating`        TINYINT      NOT NULL DEFAULT 5 COMMENT '评分 1-5',
  `content`       VARCHAR(1000) NOT NULL COMMENT '评价内容',
  `images`        JSON         DEFAULT NULL COMMENT '晒图',
  `tags`          VARCHAR(255) DEFAULT NULL COMMENT '评价标签：性价比高,排队久...',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '1 展示 0 待审 3 隐藏',
  `reply`         VARCHAR(1000) DEFAULT NULL COMMENT '商家回复',
  `reply_time`    DATETIME     DEFAULT NULL,
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`, `status`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价晒单';

CREATE TABLE IF NOT EXISTS t_complaint (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT       NOT NULL COMMENT '投诉人',
  `order_no`      VARCHAR(40)  DEFAULT NULL COMMENT '关联订单号',
  `scenic_id`     BIGINT       DEFAULT NULL COMMENT '关联景区',
  `category`      VARCHAR(32)  NOT NULL DEFAULT 'OTHER' COMMENT 'TICKET 票务 / SERVICE 服务 / REFUND 退款 / HYGIENE 卫生 / OTHER 其他',
  `title`         VARCHAR(128) NOT NULL COMMENT '投诉标题',
  `content`       TEXT         NOT NULL COMMENT '投诉内容',
  `images`        JSON         DEFAULT NULL,
  `contact`       VARCHAR(64)  DEFAULT NULL COMMENT '联系方式',
  `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待处理 1 处理中 2 已回复/已解决 3 已关闭',
  `reply`         TEXT         DEFAULT NULL COMMENT '客服回复',
  `reply_by`      VARCHAR(64)  DEFAULT NULL,
  `reply_time`    DATETIME     DEFAULT NULL,
  `ext_json`      JSON         DEFAULT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投诉客服';

CREATE TABLE IF NOT EXISTS t_content_audit (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `target_type`   VARCHAR(16)  NOT NULL COMMENT 'NOTE/REVIEW/COMMENT',
  `target_id`     BIGINT       NOT NULL,
  `action`        VARCHAR(16)  NOT NULL COMMENT 'SUBMIT 提交 / APPROVE 通过 / REJECT 驳回 / OFFLINE 下线 / HIDE 隐藏',
  `reason`        VARCHAR(255) DEFAULT NULL COMMENT '原因/说明',
  `auditor`       VARCHAR(64)  DEFAULT NULL COMMENT '审核人',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='内容审核流水';

CREATE TABLE IF NOT EXISTS t_sensitive_word (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `word`          VARCHAR(64)  NOT NULL COMMENT '敏感词',
  `level`         TINYINT      NOT NULL DEFAULT 1 COMMENT '1 拦截 2 提示/替换',
  `enabled`       TINYINT      NOT NULL DEFAULT 1,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_word` (`word`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='敏感词库（演示版，可在后台维护）';

CREATE TABLE IF NOT EXISTS t_content_like (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `target_type`   VARCHAR(16)  NOT NULL COMMENT 'NOTE / REVIEW / COMMENT',
  `target_id`     BIGINT       NOT NULL,
  `user_id`       BIGINT       NOT NULL,
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted`       TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like` (`target_type`, `target_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='点赞记录（通用）';

-- 初始敏感词（演示用，重复执行安全）
INSERT IGNORE INTO t_sensitive_word (word, level, enabled) VALUES
('赌博', 1, 1), ('诈骗', 1, 1), ('办证', 1, 1), ('刷单', 1, 1), ('代开发票', 1, 1), ('色情', 1, 1), ('暴力', 1, 1), ('加我微信', 2, 1);
