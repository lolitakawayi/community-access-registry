-- ============================================================================
-- 03 迁移脚本：为 visitor 表补充拜访时间范围字段（R3-1）
-- 背景：访客登记新增「拜访开始时间 / 拜访结束时间」，登记接口校验时间顺序，
--       门禁据此校验密码在时间范围内才有效、超出时间范围后失效。
-- 说明：先以临时默认值新增列以兼容已有数据，回填后再移除默认值，
--       最终结构保持与 01_schema.sql 一致（visit_start / visit_end 均为 NOT NULL）。
-- ============================================================================
ALTER TABLE visitor
    ADD COLUMN visit_start DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '拜访开始时间（R3-1 原文，时间范围）' AFTER reason,
    ADD COLUMN visit_end   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '拜访结束时间（R3-1 原文，时间范围）' AFTER visit_start;

-- 回填已有访客样本：使历史数据当前仍落在有效时间范围内
UPDATE visitor
SET visit_start = NOW() - INTERVAL 1 DAY,
    visit_end   = NOW() + INTERVAL 1 DAY;

ALTER TABLE visitor ALTER COLUMN visit_start DROP DEFAULT;
ALTER TABLE visitor ALTER COLUMN visit_end   DROP DEFAULT;