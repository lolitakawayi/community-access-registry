-- ============================================================================
-- 访客旧字段迁移：移除已废弃的 visit_start / visit_end
--
-- 背景：早期版本在 visitor 表中保留了非空的 visit_start / visit_end，
--       后续版本已取消访客自选来访时间段，改由门禁记录提供真实进出时间。
--       旧库若只升级了代码，登记 INSERT 会因缺少这两个非空列而失败。
--
-- 使用：先选择目标库，再执行本脚本，可重复运行（幂等）。
--   mysql -u root -p community_access_registry < sql/03_migrate_visitor_visit_range.sql
--
-- 安全：删除列前先把原值按访客 id 写入 visitor_legacy_visit_range_backup，
--       仅做备份，不参与业务读写；确认不再需要后可由管理员手工清理。
-- ============================================================================

SET @db_name = DATABASE();
SET @has_start = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'visitor' AND COLUMN_NAME = 'visit_start'
);
SET @has_end = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'visitor' AND COLUMN_NAME = 'visit_end'
);
SET @has_legacy = IF(@has_start > 0 OR @has_end > 0, 1, 0);

-- 1) 有旧列时创建备份表（已存在则保留上次结果，不覆盖）。
SET @sql = IF(@has_legacy = 1,
    'CREATE TABLE IF NOT EXISTS visitor_legacy_visit_range_backup (
        visitor_id BIGINT NOT NULL PRIMARY KEY,
        visit_start DATETIME NULL,
        visit_end DATETIME NULL,
        backed_up_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4',
    'SELECT ''visitor legacy range: no legacy columns, backup skipped'' AS migration_note');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) 按访客 id 留存旧值；只补充尚未备份的行。
SET @start_expr = IF(@has_start > 0, 'visit_start', 'NULL');
SET @end_expr = IF(@has_end > 0, 'visit_end', 'NULL');
SET @sql = IF(@has_legacy = 1,
    CONCAT('INSERT IGNORE INTO visitor_legacy_visit_range_backup (visitor_id, visit_start, visit_end) ',
           'SELECT id, ', @start_expr, ', ', @end_expr, ' FROM visitor'),
    'SELECT ''visitor legacy range: no legacy columns, data backup skipped'' AS migration_note');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3) 分别删除旧列，重复执行时自动跳过已删除的列。
SET @sql = IF(@has_start > 0,
    'ALTER TABLE visitor DROP COLUMN visit_start',
    'SELECT ''visitor legacy range: visit_start already removed'' AS migration_note');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(@has_end > 0,
    'ALTER TABLE visitor DROP COLUMN visit_end',
    'SELECT ''visitor legacy range: visit_end already removed'' AS migration_note');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 4) 返回迁移后的列结构，便于人工核对。
SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db_name AND TABLE_NAME = 'visitor'
ORDER BY ORDINAL_POSITION;
