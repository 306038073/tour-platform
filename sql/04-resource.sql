-- ============================================================
-- M2 资源域建表（tour_resource 库）
--   景区/景点/票种/分时库存/库存流水/套餐/路线套餐/商户/美食/景点活动
-- 约定同 02-user.sql（ADR-009）：统一审计列 + ext_json 扩展字段 + 逻辑删除 + IF NOT EXISTS
-- 执行：mysql -utour -pTour@2026 < sql/04-resource.sql
-- ============================================================
USE tour_resource;

-- ------------------------------------------------------------
-- t_scenic：景区（一个景区下多个景点，多个票种）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_scenic (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '景区ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '景区名称',
    city          VARCHAR(40)  NOT NULL DEFAULT ''     COMMENT '所在城市（如 南昌）',
    district      VARCHAR(40)  DEFAULT ''              COMMENT '区县',
    address       VARCHAR(255) DEFAULT ''              COMMENT '详细地址',
    lng           DECIMAL(10,6) DEFAULT NULL           COMMENT '经度（高德 GCJ-02）',
    lat           DECIMAL(10,6) DEFAULT NULL           COMMENT '纬度（高德 GCJ-02）',
    level         VARCHAR(10)  DEFAULT ''              COMMENT '等级：5A/4A/3A/无',
    intro         TEXT                                 COMMENT '景区简介',
    open_time     VARCHAR(80)  DEFAULT ''              COMMENT '开放时间说明，如 08:30-17:30',
    phone         VARCHAR(30)  DEFAULT ''              COMMENT '咨询电话',
    cover_url     VARCHAR(255) DEFAULT ''              COMMENT '封面图 URL',
    images        JSON         DEFAULT NULL            COMMENT '图集（JSON 数组）',
    rating        DECIMAL(2,1) NOT NULL DEFAULT 5.0    COMMENT '评分 0.0-5.0',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1上架 0下架',
    sort          INT          NOT NULL DEFAULT 0      COMMENT '排序（小的在前）',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_city (city),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='景区';

-- ------------------------------------------------------------
-- t_scenic_spot：景点（景区下的具体景点；详情一站式：历史/看点/消费参考/开放时间）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_scenic_spot (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '景点ID',
    scenic_id     BIGINT       NOT NULL                COMMENT '所属景区ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '景点名称',
    address       VARCHAR(255) DEFAULT ''              COMMENT '地址',
    lng           DECIMAL(10,6) DEFAULT NULL           COMMENT '经度',
    lat           DECIMAL(10,6) DEFAULT NULL           COMMENT '纬度',
    cover_url     VARCHAR(255) DEFAULT ''              COMMENT '封面图',
    images        JSON         DEFAULT NULL            COMMENT '图集（JSON 数组）',
    history       TEXT                                 COMMENT '历史/简介',
    highlights    TEXT                                 COMMENT '热门看点（分段文本或要点）',
    cost_ref      VARCHAR(500) DEFAULT ''              COMMENT '消费参考：门票/餐饮/停车等',
    open_time     VARCHAR(80)  DEFAULT ''              COMMENT '开放时间',
    phone         VARCHAR(30)  DEFAULT ''              COMMENT '电话',
    duration_min  INT          DEFAULT NULL            COMMENT '建议游玩时长（分钟）',
    rating        DECIMAL(2,1) NOT NULL DEFAULT 5.0    COMMENT '评分',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1上架 0下架',
    sort          INT          NOT NULL DEFAULT 0      COMMENT '排序',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留：标签/标签数组/交通等）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_scenic (scenic_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='景点';

-- ------------------------------------------------------------
-- t_scenic_event：景点活动（演唱会/烟花秀/节庆，供“活动日历”与景点详情展示）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_scenic_event (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '活动ID',
    scenic_id     BIGINT       NOT NULL                COMMENT '所属景区ID',
    spot_id       BIGINT       DEFAULT NULL            COMMENT '所属景点ID（可空=景区级活动）',
    title         VARCHAR(100) NOT NULL                COMMENT '活动标题',
    type          VARCHAR(20)  DEFAULT ''              COMMENT '类型：演唱会/烟花秀/节庆/展览/演出',
    start_time    DATETIME     NOT NULL                COMMENT '开始时间',
    end_time      DATETIME     NOT NULL                COMMENT '结束时间',
    location      VARCHAR(150) DEFAULT ''              COMMENT '活动地点',
    price_info    VARCHAR(100) DEFAULT ''              COMMENT '价格说明',
    cover_url     VARCHAR(255) DEFAULT ''              COMMENT '封面图',
    description   TEXT                                 COMMENT '活动详情',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1发布 0下架',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_scenic_time (scenic_id, start_time),
    KEY idx_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='景点活动';

-- ------------------------------------------------------------
-- t_ticket_type：票种（成人票/儿童票/学生票/联票…）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_ticket_type (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '票种ID',
    scenic_id      BIGINT       NOT NULL                COMMENT '所属景区ID',
    name           VARCHAR(80)  NOT NULL                COMMENT '票种名称',
    price          DECIMAL(10,2) NOT NULL DEFAULT 0     COMMENT '售价（元）',
    original_price DECIMAL(10,2) DEFAULT NULL           COMMENT '原价/划线价（元）',
    stock_daily    INT          NOT NULL DEFAULT 0      COMMENT '每日总库存（0=不限）',
    stock_mode     TINYINT      NOT NULL DEFAULT 1      COMMENT '1需选日期/分时段 0不限日期',
    max_per_order  INT          NOT NULL DEFAULT 5      COMMENT '每单限购',
    valid_days     INT          NOT NULL DEFAULT 1      COMMENT '有效天数（自游玩日起）',
    sale_start     DATETIME     DEFAULT NULL            COMMENT '开售时间（空=立即）',
    sale_end       DATETIME     DEFAULT NULL            COMMENT '停售时间（空=不限）',
    refund_rule    VARCHAR(300) DEFAULT ''              COMMENT '退改规则说明',
    use_time       VARCHAR(80)  DEFAULT ''              COMMENT '使用时间说明',
    status         TINYINT      NOT NULL DEFAULT 1      COMMENT '1在售 0停售',
    sort           INT          NOT NULL DEFAULT 0      COMMENT '排序',
    ext_json       JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted        TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_scenic (scenic_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='票种';

-- ------------------------------------------------------------
-- t_ticket_stock：票种分时库存（ticket_type + date + slot 一行；M3 预扣/回滚都改它）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_ticket_stock (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '库存ID',
    ticket_type_id BIGINT  NOT NULL                COMMENT '票种ID',
    stock_date    DATE     NOT NULL                COMMENT '游玩日期',
    slot          VARCHAR(20) NOT NULL DEFAULT 'ALL' COMMENT '时段（如 MORNING/AFTERNOON/ALL）',
    slot_name     VARCHAR(30) DEFAULT ''           COMMENT '时段显示名',
    total         INT      NOT NULL DEFAULT 0      COMMENT '当日该时段总库存',
    sold          INT      NOT NULL DEFAULT 0      COMMENT '已售/已预扣',
    price         DECIMAL(10,2) DEFAULT NULL       COMMENT '当日价（可做节假日调价，空=用票种价）',
    version       INT      NOT NULL DEFAULT 0      COMMENT '乐观锁版本号',
    ext_json      JSON     DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT  NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_ticket_date_slot (ticket_type_id, stock_date, slot),
    KEY idx_date (stock_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='票种分时库存';

-- ------------------------------------------------------------
-- t_ticket_stock_log：库存流水（预扣/释放/确认，M3 审计用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_ticket_stock_log (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '流水ID',
    stock_id      BIGINT      NOT NULL                COMMENT 't_ticket_stock.id',
    ticket_type_id BIGINT     NOT NULL                COMMENT '票种ID',
    change_type   VARCHAR(20) NOT NULL                COMMENT 'PREDUCT/PREDUCT_RELEASE/CONFIRM/ADJUST',
    delta         INT         NOT NULL                COMMENT '数量变化（正负）',
    order_no      VARCHAR(32) DEFAULT ''              COMMENT '关联订单号（幂等）',
    operator      VARCHAR(40) DEFAULT ''              COMMENT '操作人（system/admin/用户ID）',
    remark        VARCHAR(200) DEFAULT ''             COMMENT '备注',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_stock (stock_id),
    KEY idx_order (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='票种库存流水';

-- ------------------------------------------------------------
-- t_food_shop：美食店铺（食在本地：人均、坐标、招牌菜）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_food_shop (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '店铺ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '店名',
    city          VARCHAR(40)  NOT NULL DEFAULT ''     COMMENT '城市',
    address       VARCHAR(255) DEFAULT ''              COMMENT '地址',
    lng           DECIMAL(10,6) DEFAULT NULL           COMMENT '经度',
    lat           DECIMAL(10,6) DEFAULT NULL           COMMENT '纬度',
    avg_price     DECIMAL(10,2) DEFAULT NULL           COMMENT '人均消费（元）',
    signature     VARCHAR(200) DEFAULT ''              COMMENT '招牌菜',
    tags          JSON         DEFAULT NULL            COMMENT '标签数组，如 ["拌粉","瓦罐汤"]',
    intro         TEXT                                 COMMENT '介绍',
    cover_url     VARCHAR(255) DEFAULT ''              COMMENT '封面图',
    phone         VARCHAR(30)  DEFAULT ''              COMMENT '电话',
    open_time     VARCHAR(80)  DEFAULT ''              COMMENT '营业时间',
    rating        DECIMAL(2,1) NOT NULL DEFAULT 5.0    COMMENT '评分',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1上架 0下架',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_city (city),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='美食店铺';

-- ------------------------------------------------------------
-- t_food_package：美食套餐（到店核销，M3 下单用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_food_package (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '套餐ID',
    shop_id       BIGINT       NOT NULL                COMMENT '所属店铺ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '套餐名',
    price         DECIMAL(10,2) NOT NULL DEFAULT 0     COMMENT '售价',
    original_price DECIMAL(10,2) DEFAULT NULL          COMMENT '原价',
    content       TEXT                                 COMMENT '套餐内容',
    stock_daily   INT          NOT NULL DEFAULT 0      COMMENT '每日库存（0=不限）',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1在售 0停售',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_shop (shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='美食套餐';

-- ------------------------------------------------------------
-- t_merchant：商户（美食店/民宿/旅行社等入驻，审核通过后 status=1 可用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_merchant (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '商户ID',
    name          VARCHAR(80)  NOT NULL                COMMENT '商户名称',
    type          VARCHAR(20)  NOT NULL DEFAULT 'FOOD' COMMENT '类型：FOOD 美食 / LODGING 住宿 / TRAVEL 旅行社 / SHOP 商店',
    owner_user_id BIGINT       DEFAULT NULL            COMMENT '商户负责人用户ID（t_user.id，可空）',
    contact_name  VARCHAR(40)  DEFAULT ''              COMMENT '联系人',
    contact_phone VARCHAR(30)  DEFAULT ''              COMMENT '联系电话',
    city          VARCHAR(40)  DEFAULT ''              COMMENT '城市',
    address       VARCHAR(255) DEFAULT ''              COMMENT '地址',
    lng           DECIMAL(10,6) DEFAULT NULL           COMMENT '经度',
    lat           DECIMAL(10,6) DEFAULT NULL           COMMENT '纬度',
    intro         TEXT                                 COMMENT '简介',
    license_url   VARCHAR(255) DEFAULT ''              COMMENT '营业执照/资质图片',
    status        TINYINT      NOT NULL DEFAULT 0      COMMENT '0待审核 1已入驻 2已拒绝 3已停用',
    audit_remark  VARCHAR(200) DEFAULT ''              COMMENT '审核意见',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_type (type),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='商户';

-- ------------------------------------------------------------
-- t_route_package / t_route_package_item：路线套餐（可选，先建表，M6 AI 行程会复用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_route_package (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '路线套餐ID',
    scenic_id     BIGINT       DEFAULT NULL            COMMENT '所属景区（可空=跨景区线路）',
    name          VARCHAR(80)  NOT NULL                COMMENT '路线名称',
    city          VARCHAR(40)  DEFAULT ''              COMMENT '城市',
    days          INT          NOT NULL DEFAULT 1      COMMENT '行程天数',
    price         DECIMAL(10,2) NOT NULL DEFAULT 0     COMMENT '套餐价',
    intro         TEXT                                 COMMENT '包含内容/介绍',
    status        TINYINT      NOT NULL DEFAULT 1      COMMENT '1上架 0下架',
    ext_json      JSON         DEFAULT NULL            COMMENT '扩展字段（预留）',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted       TINYINT      NOT NULL DEFAULT 0      COMMENT '逻辑删除 0正常 1删除',
    PRIMARY KEY (id),
    KEY idx_city (city)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='路线套餐';

CREATE TABLE IF NOT EXISTS t_route_package_item (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '条目ID',
    package_id    BIGINT       NOT NULL                COMMENT '路线套餐ID',
    day_no        INT          NOT NULL DEFAULT 1      COMMENT '第几天',
    sort          INT          NOT NULL DEFAULT 0      COMMENT '当天顺序',
    scenic_id     BIGINT       DEFAULT NULL            COMMENT '景区ID（可空）',
    spot_id       BIGINT       DEFAULT NULL            COMMENT '景点ID（可空）',
    title         VARCHAR(100) NOT NULL                COMMENT '项目名称（如 滕王阁游览）',
    note          VARCHAR(300) DEFAULT ''              COMMENT '说明',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_package (package_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='路线套餐条目';
