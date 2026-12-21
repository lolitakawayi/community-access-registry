package com.community.registry.owner;

import com.community.registry.common.dao.BaseDao;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 楼宇数据访问（R2 业主注册确认时读取楼栋下拉数据，只读）。
 */
public class BuildingDao extends BaseDao {

    public List<Building> list() {
        List<Map<String, Object>> rows = queryList(
                "SELECT id, building_name, building_code FROM building ORDER BY building_code");
        List<Building> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Building b = new Building();
            b.setId(toLong(row.get("id")));
            b.setBuildingName(str(row.get("building_name")));
            b.setBuildingCode(str(row.get("building_code")));
            list.add(b);
        }
        return list;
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
}