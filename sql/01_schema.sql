-- ============================================================================
-- 小区进出人员登记信息管理系统 · 全量 DDL（阶段一地基契约 5.2）
-- 数据库：community_access_registry
-- 说明：
--   1) 字段严格按附件1 题目2 原文设计；
--   2) 标注「实现约定」的字段为支撑跨模块需求（R2-3 确认态 / R6-1 归类 / R4-1 账号）所必需的技术载体，
--      属基础设施，非新增功能（对应铁律二「不增功能」）；
--   3) 题目未规定主键生成方式，统一约定 BIGINT 自增主键（实现约定）。
-- ============================================================================

CREATE DATABASE IF NOT EXISTS community_access_registry
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE community_access_registry;

-- ----------------------------------------------------------------------------
-- R1-2 小区楼宇信息表 building(id, 楼宇名称, 楼宇编号)
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS building;
CREATE TABLE building (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键（实现约定）',
    building_name VARCHAR(100) NOT NULL                COMMENT '楼宇名称（R1-2 原文）',
    building_code VARCHAR(50)  NOT NULL                COMMENT '楼宇编号（R1-2 原文）',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（实现约定）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_building_name (building_name),
    UNIQUE KEY uk_building_code (building_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '小区楼宇信息表（R1-2）';

-- ----------------------------------------------------------------------------
-- R1-4 业主信息表 owner(id, 姓名, 身份证号, 手机号, 所属楼栋(外键), 门牌号, 进入密码)
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS owner;
CREATE TABLE owner (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键（实现约定）',
    name        VARCHAR(50) NOT NULL                COMMENT '姓名（R1-4 原文）',
    id_card     VARCHAR(18) NOT NULL                COMMENT '身份证号（R1-4 原文）',
    phone       VARCHAR(20)          DEFAULT NULL   COMMENT '手机号（R1-4 原文，初始化时为空）',
    building_id BIGINT      NOT NULL                COMMENT '所属楼栋-外键（R1-4 原文）',
    room_no     VARCHAR(50)          DEFAULT NULL   COMMENT '门牌号（R1-4 原文，初始化时为空）',
    password    VARCHAR(64) NOT NULL DEFAULT '123456' COMMENT '进入密码（R1-4 原文，统一初始化 123456）',
    confirmed   TINYINT(1)  NOT NULL DEFAULT 0      COMMENT '是否已确认修改（实现约定：0未确认 1已确认，支撑 R2-3）',
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（实现约定）',
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间（实现约定）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_owner_id_card (id_card),
    KEY idx_owner_building (building_id),
    CONSTRAINT fk_owner_building FOREIGN KEY (building_id) REFERENCES building (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '业主信息表（R1-4）';

-- ----------------------------------------------------------------------------
-- R5-1 小区进出人员信息表 access_record(id, 姓名, 是否业主, 身份号, 手机号, 进入时间, 离开时间)
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS access_record;
CREATE TABLE access_record (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键（实现约定）',
    name       VARCHAR(50) NOT NULL                COMMENT '姓名（R5-1 原文）',
    is_owner   TINYINT(1)  NOT NULL                COMMENT '是否业主（R5-1 原文：1业主 0非业主）',
    id_card    VARCHAR(18)          DEFAULT NULL   COMMENT '身份号（R5-1 原文）',
    phone      VARCHAR(20)          DEFAULT NULL   COMMENT '手机号（R5-1 原文）',
    enter_time DATETIME    NOT NULL                COMMENT '进入时间（R5-1 原文）',
    leave_time DATETIME             DEFAULT NULL   COMMENT '离开时间（R5-1 原文）',
    PRIMARY KEY (id),
    KEY idx_access_name (name),
    KEY idx_access_enter_time (enter_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '小区进出人员信息表（R5-1）';

-- ----------------------------------------------------------------------------
-- R3-1 访客来访登记数据载体 visitor（实现载体，非新增功能）
-- 字段依据：姓名 / 身份证号 / 手机号 / 来访事由 / 时间范围 / 8位唯一密码（R3-1 原文）
--           category 为 R6-1 事由自动归类结果（实现约定）
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS visitor;
CREATE TABLE visitor (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键（实现约定）',
    name        VARCHAR(50)  NOT NULL                COMMENT '姓名（R3-1 原文）',
    id_card     VARCHAR(18)  NOT NULL                COMMENT '身份证号（R3-1 原文）',
    phone       VARCHAR(20)  NOT NULL                COMMENT '手机号（R3-1 原文）',
    reason      VARCHAR(200) NOT NULL                COMMENT '来访事由（R3-1 原文）',
    visit_start DATETIME     NOT NULL                COMMENT '拜访开始时间（R3-1 原文，时间范围）',
    visit_end   DATETIME     NOT NULL                COMMENT '拜访结束时间（R3-1 原文，时间范围）',
    category    VARCHAR(50)           DEFAULT NULL   COMMENT '事由自动归类结果（实现约定，支撑 R6-1）',
    password    VARCHAR(8)   NOT NULL                COMMENT '8位访客密码（R3-1 原文，唯一）',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（实现约定）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_visitor_password (password)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '访客来访登记数据载体（R3-1 实现载体）';

-- ----------------------------------------------------------------------------
-- R4-1 管理员账号 admin（实现载体，非新增功能）
-- 密码存储约定：SHA-256 哈希（见 docs/接口契约文档.md）
-- ----------------------------------------------------------------------------
DROP TABLE IF EXISTS admin;
CREATE TABLE admin (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键（实现约定）',
    username   VARCHAR(50)  NOT NULL                COMMENT '管理员账号（实现约定，支撑 R4-1）',
    password   VARCHAR(64)  NOT NULL                COMMENT '管理员密码-SHA256哈希（实现约定，支撑 R4-1）',
    usb_key    VARCHAR(100) NOT NULL                COMMENT '优盾校验值（R4-1 优盘模拟优盾，实现载体）',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（实现约定）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理员账号（R4-1 实现载体）';