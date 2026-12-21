package com.community.registry.auth;

import com.community.registry.common.dao.BaseDao;

import java.util.Map;

/**
 * 管理员账号数据访问（R4-1）。
 * 只负责读取 admin 表，校验逻辑在 LoginServlet 中完成。
 */
public class AdminAuthDao extends BaseDao {

    /** 按账号查询管理员（含密码哈希与优盾校验值）。 */
    public Map<String, Object> findByUsername(String username) {
        return queryOne("SELECT id, username, password, usb_key FROM admin WHERE username = ?", username);
    }
}
