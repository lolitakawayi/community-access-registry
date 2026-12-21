package com.community.registry.admin.dao;

import com.community.registry.common.dao.BaseDao;

import java.util.List;
import java.util.Map;

/**
 * 楼栋信息 DAO（R1-3，B1 尤哲希）。
 * 仅负责 building 表的增删改查与唯一性探测，业务规则收敛在 BuildingService。
 */
public class BuildingDao extends BaseDao {

    public List<Map<String, Object>> list(String keyword) {
        String sql = "SELECT id, building_name, building_code, "
                + "DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') AS created_at "
                + "FROM building";
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql += " WHERE building_name LIKE ? OR building_code LIKE ? ORDER BY id ASC";
            return queryList(sql, like, like);
        }
        return queryList(sql + " ORDER BY id ASC");
    }

    public boolean existsByName(String name, Long excludeId) {
        String sql = "SELECT COUNT(*) AS c FROM building WHERE building_name = ?";
        if (excludeId != null) {
            return count(sql + " AND id <> ?", name, excludeId) > 0;
        }
        return count(sql, name) > 0;
    }

    public boolean existsByCode(String code, Long excludeId) {
        String sql = "SELECT COUNT(*) AS c FROM building WHERE building_code = ?";
        if (excludeId != null) {
            return count(sql + " AND id <> ?", code, excludeId) > 0;
        }
        return count(sql, code) > 0;
    }

    public int insert(String name, String code) {
        return update("INSERT INTO building (building_name, building_code) VALUES (?, ?)", name, code);
    }

    public int update(long id, String name, String code) {
        return update("UPDATE building SET building_name = ?, building_code = ? WHERE id = ?", name, code, id);
    }

    public int delete(long id) {
        return update("DELETE FROM building WHERE id = ?", id);
    }

    public int countOwnersByBuilding(long buildingId) {
        return (int) count("SELECT COUNT(*) AS c FROM owner WHERE building_id = ?", buildingId);
    }

    private long count(String sql, Object... params) {
        Map<String, Object> row = queryOne(sql, params);
        return row == null ? 0L : ((Number) row.get("c")).longValue();
    }
}