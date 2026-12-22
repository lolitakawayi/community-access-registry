package com.community.registry.owner;

import com.community.registry.common.dao.BaseDao;

import java.util.Map;

/**
 * 业主数据访问（R2 业主注册确认与修改）。
 *
 * <p>边界约束（集成点 I2）：本 DAO 只读校验原始业主信息，写入时仅更新
 * {@code phone}、{@code room_no}、{@code password} 三个字段并将 {@code confirmed} 置 1，
 * 不 ALTER 表、不改其他字段。
 */
public class OwnerDao extends BaseDao {

    /** 按姓名 + 身份证号 + 所属楼栋校验原始业主信息（R2-2）。 */
    public Owner findByInfo(String name, String idCard, Long buildingId) {
        Map<String, Object> row = queryOne(
                "SELECT o.id, o.name, o.id_card, o.phone, o.building_id, o.room_no, o.password, "
                        + "CAST(o.confirmed AS SIGNED) AS confirmed, b.building_name "
                        + "FROM owner o "
                        + "JOIN building b ON o.building_id = b.id "
                        + "WHERE o.name = ? AND o.id_card = ? AND o.building_id = ?",
                name, idCard, buildingId);
        if (row == null) {
            return null;
        }
        Owner o = new Owner();
        o.setId(toLong(row.get("id")));
        o.setName(str(row.get("name")));
        o.setIdCard(str(row.get("id_card")));
        o.setPhone(str(row.get("phone")));
        o.setBuildingId(toLong(row.get("building_id")));
        o.setRoomNo(str(row.get("room_no")));
        o.setPassword(str(row.get("password")));
        o.setConfirmed(toInt(row.get("confirmed")));
        o.setBuildingName(str(row.get("building_name")));
        return o;
    }

    /** 确认并修改手机号 / 门牌号 / 进入密码，同时将确认态置 1（R2-2，R2-3）。 */
    public int confirm(Long id, String phone, String roomNo, String password) {
        return update(
                "UPDATE owner SET phone = ?, room_no = ?, password = ?, confirmed = 1 WHERE id = ?",
                phone, roomNo, password, id);
    }

    private static String str(Object v) {
        return v == null ? null : v.toString();
    }

    private static Long toLong(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        return Long.valueOf(v.toString());
    }

    private static Integer toInt(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        if (v instanceof Boolean) {
            return (Boolean) v ? 1 : 0;
        }
        return Integer.valueOf(v.toString());
    }
}