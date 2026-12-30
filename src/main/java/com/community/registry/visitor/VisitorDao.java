package com.community.registry.visitor;

import com.community.registry.common.dao.BaseDao;

/**
 * 访客数据访问（R3-1 访客来访登记）。
 * 密码唯一性由 uk_visitor_password 唯一约束兜底，本类提供 existsPassword 预检查。
 */
public class VisitorDao extends BaseDao {

    public boolean existsPassword(String password) {
        return queryOne("SELECT 1 FROM visitor WHERE password = ?", password) != null;
    }

    public int insert(Visitor v) {
        return update("INSERT INTO visitor (name, id_card, phone, reason, visit_start, visit_end, category, password) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                v.getName(), v.getIdCard(), v.getPhone(), v.getReason(),
                v.getVisitStart(), v.getVisitEnd(), v.getCategory(),
                v.getPassword());
    }
}