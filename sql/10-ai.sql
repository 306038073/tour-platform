-- ============================================================
-- 智慧文旅 · M6 AI 模块表（2026-12-30）
-- 与《外部数据接入设计》《功能路线图》对齐：行程规划/会话/知识库/AI 指标
-- 可在 MySQL 8.0 中重复执行（IF NOT EXISTS）
-- ============================================================

-- AI 对话会话（一次行程规划/问答 = 一个会话）
CREATE TABLE IF NOT EXISTS tour_ai.t_ai_conversation (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  user_id      BIGINT       NOT NULL COMMENT '所属用户',
  scene        VARCHAR(32)  NOT NULL DEFAULT 'PLAN' COMMENT '场景：PLAN 行程规划 / CHAT 问答 / LIVE 实时路线 / GUIDE 语音导游',
  title        VARCHAR(128) DEFAULT NULL COMMENT '会话标题',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1 进行中 2 已归档',
  ext_json     JSON         DEFAULT NULL COMMENT '扩展（预留）',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_conv_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 会话';

-- AI 对话消息（用户提问/工具调用细节/最终回答都落这里，可回放）
CREATE TABLE IF NOT EXISTS tour_ai.t_ai_message (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  conversation_id BIGINT    NOT NULL COMMENT '会话 id',
  role         VARCHAR(16)  NOT NULL COMMENT 'user / assistant / tool / system',
  content      TEXT         COMMENT '消息文本（plan 场景是结构化 JSON 字符串）',
  plan_json    JSON         DEFAULT NULL COMMENT '结构化行程（仅 assistant 规划结果）',
  model        VARCHAR(64)  DEFAULT NULL COMMENT '实际使用的模型（路由后的）',
  latency_ms   INT          DEFAULT NULL COMMENT '回答耗时（毫秒）',
  cached       TINYINT      NOT NULL DEFAULT 0 COMMENT '1=命中语义缓存',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_msg_conv (conversation_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 消息';

-- AI 知识库（景点讲解词/攻略素材/运营话术；检索用）
CREATE TABLE IF NOT EXISTS tour_ai.t_ai_knowledge (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  category     VARCHAR(32)  NOT NULL DEFAULT 'SPOT' COMMENT 'SPOT 景点讲解 / GUIDE 攻略 / FAQ 问答库 / COPY 运营文案',
  title        VARCHAR(128) NOT NULL,
  content      TEXT         NOT NULL COMMENT '正文',
  tags         VARCHAR(255) DEFAULT NULL COMMENT '逗号分隔标签',
  source       VARCHAR(32)  NOT NULL DEFAULT 'manual' COMMENT 'manual / scenic / amap',
  ref_id       BIGINT       DEFAULT NULL COMMENT '关联业务 id（如 scenic_spot.id）',
  enabled      TINYINT      NOT NULL DEFAULT 1,
  ext_json     JSON         DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_kb_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 知识库';

-- 行程规划记录（可保存/分享/同款路线；行程详情直接存 plan_json 快照）
CREATE TABLE IF NOT EXISTS tour_ai.t_route_plan (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  plan_no      VARCHAR(48)  NOT NULL COMMENT '行程编号（可分享）',
  user_id      BIGINT       NOT NULL COMMENT '作者用户',
  city         VARCHAR(32)  NOT NULL COMMENT '城市',
  days         INT          NOT NULL DEFAULT 1 COMMENT '天数',
  title        VARCHAR(128) NOT NULL COMMENT '行程标题',
  plan_json    JSON         NOT NULL COMMENT '结构化行程（含真实距离/时长/天气/来源标注）',
  summary      VARCHAR(512) DEFAULT NULL COMMENT '一句话简介',
  is_public    TINYINT      NOT NULL DEFAULT 0 COMMENT '1 公开可被「同款路线」抄',
  use_count    INT          NOT NULL DEFAULT 0 COMMENT '被抄次数',
  ext_json     JSON         DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_plan_no (plan_no),
  KEY idx_plan_user (user_id),
  KEY idx_plan_city (city, is_public)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 行程（可保存/分享）';

-- AI 反馈（点赞/点踩 + 文字），供运营助手做情感分析/差评预警
CREATE TABLE IF NOT EXISTS tour_ai.t_ai_feedback (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  user_id      BIGINT       DEFAULT NULL,
  scene        VARCHAR(32)  NOT NULL DEFAULT 'PLAN',
  ref_no       VARCHAR(48)  DEFAULT NULL COMMENT '关联编号（如行程 plan_no）',
  rating       TINYINT      NOT NULL COMMENT '1 赞 / -1 踩',
  content      VARCHAR(512) DEFAULT NULL COMMENT '反馈内容',
  sentiment    VARCHAR(16)  DEFAULT NULL COMMENT 'POSITIVE / NEGATIVE / NEUTRAL（运营助手分析得出）',
  handled      TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已处理',
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted      TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_fb_scene (scene, rating)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 结果反馈';

-- AI 调用指标（语义缓存/路由/评测 都要靠它出数）
CREATE TABLE IF NOT EXISTS tour_ai.t_ai_invoke_log (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  scene        VARCHAR(32)  NOT NULL COMMENT 'PLAN / CHAT / GUIDE / OPS / ROUTE',
  route_mode   VARCHAR(16)  NOT NULL DEFAULT 'AUTO' COMMENT 'AUTO / FAST / DEEP（级联路由结果）',
  model        VARCHAR(64)  DEFAULT NULL COMMENT '实际模型（本地规则 / 大模型名）',
  prompt_key   VARCHAR(64)  DEFAULT NULL COMMENT '语义缓存命中的意图键',
  cache_hit    TINYINT      NOT NULL DEFAULT 0 COMMENT '1 语义缓存命中',
  fallback     TINYINT      NOT NULL DEFAULT 0 COMMENT '1 外部大模型不可用→规则兜底',
  latency_ms   INT          DEFAULT NULL,
  success      TINYINT      NOT NULL DEFAULT 1,
  error_msg    VARCHAR(255) DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_invoke_scene (scene, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 调用指标';

-- 语义缓存（精确 key 存 Redis；这里落库一份用于评测/回放；embedding 先存 intent 文本）
CREATE TABLE IF NOT EXISTS tour_ai.t_ai_semantic_cache (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  scene        VARCHAR(32)  NOT NULL,
  intent       VARCHAR(255) NOT NULL COMMENT '归一化后的意图文本',
  intent_hash  VARCHAR(64)  NOT NULL COMMENT 'sha256(intent) 前 16 位，作缓存键',
  result_json  JSON         NOT NULL COMMENT '缓存的结果（plan_json 等）',
  hit_count    INT          NOT NULL DEFAULT 0,
  expire_at    DATETIME     DEFAULT NULL,
  create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_intent_hash (intent_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 语义缓存';
