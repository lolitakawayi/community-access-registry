package com.community.registry.query;

import com.community.registry.common.dao.BaseDao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 进出记录查询（R4-2）。
 * 支持三类查询：按进入时间范围、按姓名模糊、姓名 + 时间范围组合。
 */
public class AccessQueryDao extends BaseDao {

    public List<Map<String, Object>> search(String name, String start, String end) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, name, CAST(is_owner AS SIGNED) AS isOwner, id_card AS idCard, phone, " +
                "DATE_FORMAT(enter_time, '%Y-%m-%d %H:%i:%s') AS enterTime, " +
                "DATE_FORMAT(leave_time, '%Y-%m-%d %H:%i:%s') AS leaveTime " +
                "FROM access_record WHERE 1 = 1");

        List<Object> params = new ArrayList<>();

        if (name != null && !name.trim().isEmpty()) {
            sql.append(" AND name LIKE ?");
            params.add("%" + name.trim() + "%");
        }
        if (start != null && !start.trim().isEmpty()) {
            sql.append(" AND enter_time >= ?");
            params.add(normalizeTime(start, false));
        }
        if (end != null && !end.trim().isEmpty()) {
            sql.append(" AND enter_time <= ?");
            params.add(normalizeTime(end, true));
        }
        sql.append(" ORDER BY enter_time DESC, id DESC");

        return queryList(sql.toString(), params.toArray());
    }

    /** 把前端传入的时间统一成 "yyyy-MM-dd HH:mm:ss"，方便传给 JDBC 比较。 */
    static String normalizeTime(String raw, boolean endBound) {
        String s = raw.trim().replace('T', ' ');
        if (s.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return s + (endBound ? " 23:59:59" : " 00:00:00");
        }
        if (s.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")) {
            return s + ":00";
        }
        if (s.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}")) {
            return s;
        }
        throw new IllegalArgumentException("时间格式不正确：" + raw);
    }
}
