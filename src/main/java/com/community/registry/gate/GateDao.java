package com.community.registry.gate;

import com.community.registry.common.dao.BaseDao;

import java.util.List;
import java.util.Map;

/** 门禁进出登记数据访问（R5）。 */
public class GateDao extends BaseDao {

    /** 同名业主可能有多个，全部取出后在 Servlet 里结合密码/确认态判断。 */
    public List<Map<String, Object>> findOwnersByName(String name) {
        return queryList("SELECT id, name, id_card, phone, password, confirmed FROM owner WHERE name = ?", name);
    }

    public Map<String, Object> findVisitorByPassword(String password) {
        return queryOne(
                "SELECT id, name, id_card, phone, password, "
                + "DATE_FORMAT(visit_start, '%Y-%m-%d %H:%i:%s') AS visitStart, "
                + "DATE_FORMAT(visit_end, '%Y-%m-%d %H:%i:%s') AS visitEnd, "
                + "CASE WHEN NOW() < visit_start THEN 'not_started' "
                + "     WHEN NOW() > visit_end THEN 'expired' "
                + "     ELSE 'valid' END AS windowStatus "
                + "FROM visitor WHERE password = ?", password);
    }

    /** 该人员当前未登记的进入记录（leave_time 为空）。 */
    public Map<String, Object> findOpenRecord(String name, int isOwner, String idCard) {
        return queryOne(
                "SELECT id FROM access_record WHERE name = ? AND is_owner = ? AND id_card = ? " +
                "AND leave_time IS NULL ORDER BY enter_time DESC, id DESC LIMIT 1",
                name, isOwner, idCard);
    }

    public int insertEnter(String name, int isOwner, String idCard, String phone) {
        return update("INSERT INTO access_record(name, is_owner, id_card, phone, enter_time) VALUES (?, ?, ?, ?, NOW())",
                name, isOwner, idCard, phone);
    }

    public int markLeave(long recordId) {
        return update("UPDATE access_record SET leave_time = NOW() WHERE id = ?", recordId);
    }

    public Map<String, Object> findRecordById(long id) {
        return queryOne(
                "SELECT id, name, CAST(is_owner AS SIGNED) AS isOwner, id_card AS idCard, phone, " +
                "DATE_FORMAT(enter_time, '%Y-%m-%d %H:%i:%s') AS enterTime, " +
                "DATE_FORMAT(leave_time, '%Y-%m-%d %H:%i:%s') AS leaveTime " +
                "FROM access_record WHERE id = ?", id);
    }
}