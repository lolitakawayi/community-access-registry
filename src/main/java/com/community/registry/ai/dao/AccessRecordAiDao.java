package com.community.registry.ai.dao;

import com.community.registry.ai.service.QuerySpec;
import com.community.registry.common.dao.BaseDao;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 进出记录只读查询 DAO（R6-2，B1 尤哲希，对应集成点 I4）。
 * 仅按 {@link QuerySpec} 组装只读 SQL 查询 access_record 表，不写入任何业务数据（写入归 B3 R5-2/R5-3）。
 */
public class AccessRecordAiDao extends BaseDao {

    private static final String SELECT = "SELECT id, name, CAST(is_owner AS SIGNED) AS is_owner, "
            + "id_card, phone, "
            + "DATE_FORMAT(enter_time, '%Y-%m-%d %H:%i:%s') AS enter_time, "
            + "DATE_FORMAT(leave_time, '%Y-%m-%d %H:%i:%s') AS leave_time "
            + "FROM access_record";

    public List<Map<String, Object>> query(QuerySpec spec) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (spec.startTime != null) {
            sql.append(" AND enter_time >= ?");
            params.add(Timestamp.valueOf(spec.startTime));
        }
        if (spec.endTime != null) {
            sql.append(" AND enter_time <= ?");
            params.add(Timestamp.valueOf(spec.endTime));
        }
        if (spec.timeAfter != null) {
            sql.append(" AND TIME(enter_time) >= ?");
            params.add(spec.timeAfter.toString());
        }
        if (spec.timeBefore != null) {
            sql.append(" AND TIME(enter_time) <= ?");
            params.add(spec.timeBefore.toString());
        }
        if (spec.isOwner != null) {
            sql.append(" AND is_owner = ?");
            params.add(spec.isOwner);
        }
        sql.append(" ORDER BY enter_time DESC");
        return queryList(sql.toString(), params.toArray());
    }
}