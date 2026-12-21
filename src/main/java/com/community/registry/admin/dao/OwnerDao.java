package com.community.registry.admin.dao;

import com.community.registry.common.dao.BaseDao;

import java.util.List;
import java.util.Map;

/**
 * 业主信息 DAO（R1-5，B1 尤哲希）。
 * 新增业主仅写入姓名 / 身份证号 / 所属楼栋，手机号与门牌号为空、进入密码统一 123456（R1-5 原文）。
 */
public class OwnerDao extends BaseDao {

    /** 业主进入密码统一初始化值（R1-5 原文：统一初始化密码为 123456）。 */
    public static final String INIT_PASSWORD = "123456";

    public List<Map<String, Object>> list(String keyword) {
        String sql = "SELECT o.id, o.name, o.id_card, o.phone, o.building_id, b.building_name, "
                + "o.room_no, o.password, CAST(o.confirmed AS SIGNED) AS confirmed "
                + "FROM owner o LEFT JOIN building b ON o.building_id = b.id";
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            sql += " WHERE o.name LIKE ? OR o.id_card LIKE ? ORDER BY o.id ASC";
            return queryList(sql, like, like);
        }
        return queryList(sql + " ORDER BY o.id ASC");
    }

    public boolean existsByIdCard(String idCard, Long excludeId) {
        String sql = "SELECT COUNT(*) AS c FROM owner WHERE id_card = ?";
        if (excludeId != null) {
            return count(sql + " AND id <> ?", idCard, excludeId) > 0;
        }
        return count(sql, idCard) > 0;
    }

    public boolean buildingExists(long buildingId) {
        return count("SELECT COUNT(*) AS c FROM building WHERE id = ?", buildingId) > 0;
    }

    public int insert(String name, String idCard, long buildingId) {
        return update("INSERT INTO owner (name, id_card, phone, building_id, room_no, password, confirmed) "
                + "VALUES (?, ?, NULL, ?, NULL, ?, 0)", name, idCard, buildingId, INIT_PASSWORD);
    }

    public int update(long id, String name, String idCard, long buildingId,
                      String phone, String roomNo, String password) {
        if (password != null && !password.trim().isEmpty()) {
            return update("UPDATE owner SET name = ?, id_card = ?, building_id = ?, phone = ?, room_no = ?, password = ? "
                    + "WHERE id = ?", name, idCard, buildingId, emptyToNull(phone), emptyToNull(roomNo), password.trim(), id);
        }
        return update("UPDATE owner SET name = ?, id_card = ?, building_id = ?, phone = ?, room_no = ? WHERE id = ?",
                name, idCard, buildingId, emptyToNull(phone), emptyToNull(roomNo), id);
    }

    public int delete(long id) {
        return update("DELETE FROM owner WHERE id = ?", id);
    }

    private long count(String sql, Object... params) {
        Map<String, Object> row = queryOne(sql, params);
        return row == null ? 0L : ((Number) row.get("c")).longValue();
    }

    private String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}