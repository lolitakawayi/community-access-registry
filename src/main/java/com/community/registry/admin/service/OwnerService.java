package com.community.registry.admin.service;

import com.community.registry.admin.dao.OwnerDao;

import java.util.List;
import java.util.Map;

/**
 * 业主信息初始化业务（R1-5，B1 尤哲希）。
 * 新增业主仅接收姓名 / 所属楼宇 / 身份证号，手机号与门牌号保持为空、进入密码统一 123456。
 */
public class OwnerService {

    /** 业主进入密码统一初始化值（R1-5 原文）。 */
    public static final String DEFAULT_PASSWORD = OwnerDao.INIT_PASSWORD;

    private final OwnerDao dao = new OwnerDao();

    public List<Map<String, Object>> list(String keyword) {
        return dao.list(keyword);
    }

    public void add(String name, String idCard, long buildingId) {
        String n = trim(name);
        String ic = trim(idCard);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("业主姓名不能为空");
        }
        if (ic.isEmpty()) {
            throw new IllegalArgumentException("身份证号不能为空");
        }
        if (!dao.buildingExists(buildingId)) {
            throw new IllegalArgumentException("所属楼栋不存在");
        }
        if (dao.existsByIdCard(ic, null)) {
            throw new IllegalArgumentException("身份证号已存在");
        }
        dao.insert(n, ic, buildingId);
    }

    public void update(long id, String name, String idCard, long buildingId,
                       String phone, String roomNo, String password) {
        String n = trim(name);
        String ic = trim(idCard);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("业主姓名不能为空");
        }
        if (ic.isEmpty()) {
            throw new IllegalArgumentException("身份证号不能为空");
        }
        if (!dao.buildingExists(buildingId)) {
            throw new IllegalArgumentException("所属楼栋不存在");
        }
        if (dao.existsByIdCard(ic, id)) {
            throw new IllegalArgumentException("身份证号已存在");
        }
        if (dao.update(id, n, ic, buildingId, phone, roomNo, password) == 0) {
            throw new IllegalArgumentException("业主不存在");
        }
    }

    public void delete(long id) {
        if (dao.delete(id) == 0) {
            throw new IllegalArgumentException("业主不存在");
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}