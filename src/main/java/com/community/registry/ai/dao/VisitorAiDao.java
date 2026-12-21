package com.community.registry.ai.dao;

import com.community.registry.common.dao.BaseDao;

import java.util.List;
import java.util.Map;

/**
 * 访客数据只读/归类 DAO（R6-1，B1 尤哲希，对应集成点 I3 访客表共用）。
 * 仅读取访客登记数据并回填 R6-1 的 category 归类结果，不新增/删除访客记录（写入归 B2 R3-1）。
 */
public class VisitorAiDao extends BaseDao {

    public List<Map<String, Object>> list() {
        return queryList("SELECT id, name, id_card, phone, reason, category, "
                + "DATE_FORMAT(visit_start, '%Y-%m-%d %H:%i:%s') AS visit_start, "
                + "DATE_FORMAT(visit_end, '%Y-%m-%d %H:%i:%s') AS visit_end "
                + "FROM visitor ORDER BY id DESC");
    }

    /** 查询尚未归类（category 为空）的访客记录，供自动归类回填。 */
    public List<Map<String, Object>> listUnclassified() {
        return queryList("SELECT id, reason FROM visitor "
                + "WHERE reason IS NOT NULL AND (category IS NULL OR category = '') ORDER BY id ASC");
    }

    public int updateCategory(long id, String category) {
        return update("UPDATE visitor SET category = ? WHERE id = ?", category, id);
    }

    /** 按类别统计访客数量（支撑 R6-1「按类别统计访客数据」）。 */
    public List<Map<String, Object>> statistics() {
        return queryList("SELECT COALESCE(NULLIF(category, ''), '未分类') AS category, COUNT(*) AS cnt "
                + "FROM visitor GROUP BY category ORDER BY cnt DESC, category ASC");
    }
}