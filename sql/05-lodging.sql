-- ============================================================
-- M2 住宿域建表（tour_lodging 库）
--   民宿/酒店、房型、房态日历（单日库存+价格）、调价记录
-- 约定同 02-user.sql（ADR-009）：统一审计列 + ext_json + 逻辑删除 + IF NOT EXISTS
-- 执行：mysql -utour -pTour@2026 < sql/05-lodging.sql
-- ============================================================
USE tour_lodging;

-- ------------------------------------------------------------
-- t_homestay：民宿/酒店（一个住宿下有多个房型）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_homestay (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '住宿ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '名称',
    type          VARCHAR(20)  NOT NULL DEFAULT 'HOTEL' COMMENT '类型：HOTEL 酒店 / HOMESTAY 民宿 / INN 客栈',
    merchant_id   BIGINT       DEFAULT NULL            COMMENT '归属商户ID（tour_resource.t_merchant.id，可空）',
    city          VARCHAR(40)  NOT NULL DEFAULT ''     COMMENT '城市',
    district      VARCHAR(40)  DEFAULT ''              COMMENT '区县',
    address       VARCHAR(255) DEFAULT ''              COMMENT '地址',
    lng           DECIMAL(10,6) DEFAULT NULL           COMMENT '经度',
    lat           DECIMAL(10,6) DEFAULT NULL           COMMENT '纬度',
    intro         TEXT                                 COMMENT '简介',
    facilities    JSON         DEFAULT NULL            COMMENT '设施标签数组，如 ["免费WiFi","停车场","早餐"]',
    cover_url     VARCHAR(255) DEFAULT ''              COMMENT '封面图',
    images        JSON         DEFAULT NULL            COMMENT '图集',
    phone         VARCHAR(30)  DEFAULT ''              COMMENT '电话',
    check_in_time VARCHAR(20)  DEFAULT '14:00'         COMMENT '入住时间',
    check_out_time VARCHAR(20) DEFAULT '12:00'         COMMENT '退房时间',
    rating        DECIMAL(2,1) NOT NULL DEFAULT 5.0    COMMENT '评分',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1上架 0下架',
    sort          INT          NOT NULL DEFAULT 0      COMMENT '排序',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_city (city),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='民宿/酒店';

-- ------------------------------------------------------------
-- t_room_type：房型（大床房/双床房/套房…）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_room_type (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '房型ID',
    homestay_id   BIGINT       NOT NULL                COMMENT '所属住宿ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '房型名称',
    bed_type      VARCHAR(40)  DEFAULT ''              COMMENT '床型',
    area          INT          DEFAULT NULL            COMMENT '面积（㎡）',
    max_guests    INT          NOT NULL DEFAULT 2      COMMENT '可住人数',
    has_breakfast TINYINT      NOT NULL DEFAULT 0      COMMENT '含早餐 0否 1是',
    base_price    DECIMAL(10,2) NOT NULL DEFAULT 0     COMMENT '门市价（元/晚）',
    total_rooms   INT          NOT NULL DEFAULT 0      COMMENT '房间总数（默认每日库存）',
    images        JSON         DEFAULT NULL            COMMENT '图集',
    intro         VARCHAR(500) DEFAULT ''              COMMENT '房型说明',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1在售 0停售',
    sort          INT          NOT NULL DEFAULT 0      COMMENT '排序',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_homestay (homestay_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='房型';

-- ------------------------------------------------------------
-- t_room_calendar：房态日历（room_type + 日期 一行：当日库存 + 当日价）
-- 没建日历的日子按房型默认价/总房数理解；M3 下单按天预扣
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_room_calendar (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日历ID',
    room_type_id  BIGINT       NOT NULL                COMMENT '房型ID',
    stay_date     DATE         NOT NULL                COMMENT '入住日期',
    total         INT          NOT NULL DEFAULT 0      COMMENT '当日总房数',
    sold          INT          NOT NULL DEFAULT 0      COMMENT '当日已售',
    price         DECIMAL(10,2) NOT NULL DEFAULT 0     COMMENT '当日价',
    version       INT          NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_room_date (room_type_id, stay_date),
    KEY idx_date (stay_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='房态日历';

-- ------------------------------------------------------------
-- t_room_price_log：调价记录（谁在什么时候把哪天的价从多少调到多少）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_room_price_log (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录ID',
    room_type_id  BIGINT       NOT NULL                COMMENT '房型ID',
    stay_date     DATE         DEFAULT NULL            COMMENT '影响的日期（空=批量/具体见 remark）',
    old_price     DECIMAL(10,2) DEFAULT NULL           COMMENT '原价',
    new_price     DECIMAL(10,2) DEFAULT NULL           COMMENT '新价',
    operator      VARCHAR(40)  DEFAULT ''              COMMENT '操作人',
    remark        VARCHAR(200) DEFAULT ''              COMMENT '备注',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_room_date (room_type_id, stay_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='房型调价记录';
