package com.community.registry.admin.service;

import com.community.registry.admin.dao.BuildingDao;

import java.util.List;
import java.util.Map;

/**
 * 楼栋信息业务（R1-3，B1 尤哲希）。
 * 名称与编号唯一性校验在这里执行，命中约束时抛出带中文提示的 IllegalArgumentException。
 */
public class BuildingService {

    private final BuildingDao dao = new BuildingDao();

    public List<Map<String, Object>> list(String keyword) {
        return dao.list(keyword);
    }

    public void add(String name, String code) {
        String n = trim(name);
        String c = trim(code);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("楼栋名称不能为空");
        }
        if (c.isEmpty()) {
            throw new IllegalArgumentException("楼栋编号不能为空");
        }
        if (dao.existsByName(n, null)) {
            throw new IllegalArgumentException("楼栋名称已存在");
        }
        if (dao.existsByCode(c, null)) {
            throw new IllegalArgumentException("楼栋编号已存在");
        }
        dao.insert(n, c);
    }

    public void update(long id, String name, String code) {
        String n = trim(name);
        String c = trim(code);
        if (n.isEmpty()) {
            throw new IllegalArgumentException("楼栋名称不能为空");
        }
        if (c.isEmpty()) {
            throw new IllegalArgumentException("楼栋编号不能为空");
        }
        if (dao.existsByName(n, id)) {
            throw new IllegalArgumentException("楼栋名称已存在");
        }
        if (dao.existsByCode(c, id)) {
            throw new IllegalArgumentException("楼栋编号已存在");
        }
        if (dao.update(id, n, c) == 0) {
            throw new IllegalArgumentException("楼栋不存在");
        }
    }

    public void delete(long id) {
        if (dao.countOwnersByBuilding(id) > 0) {
            throw new IllegalArgumentException("该楼栋下存在业主信息，无法删除");
        }
        if (dao.delete(id) == 0) {
            throw new IllegalArgumentException("楼栋不存在");
        }
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}