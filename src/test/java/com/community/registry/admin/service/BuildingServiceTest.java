package com.community.registry.admin.service;

import com.community.registry.admin.dao.BuildingDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 楼栋信息管理单元测试（R1-3，TC-2/TC-3）。
 * 覆盖：新增 / 修改 / 删除 / 查询，以及楼栋名称与编号的唯一性校验。
 */
class BuildingServiceTest {

    private final BuildingService service = new BuildingService();
    private final BuildingDao dao = new BuildingDao();

    private String name;
    private String code;

    @BeforeEach
    void setUp() {
        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        name = "测试楼栋" + suffix;
        code = "T" + suffix;
        cleanup();
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    @Test
    void addShouldPersistBuilding() {
        service.add(name, code);
        List<Map<String, Object>> list = service.list(name);
        assertTrue(list.stream().anyMatch(b -> name.equals(b.get("building_name"))),
                "新增后应能按名称查询到该楼栋");
    }

    @Test
    void addDuplicateNameShouldFail() {
        service.add(name, code);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.add(name, code + "X"));
        assertEquals("楼栋名称已存在", ex.getMessage());
    }

    @Test
    void addDuplicateCodeShouldFail() {
        service.add(name, code);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.add(name + "X", code));
        assertEquals("楼栋编号已存在", ex.getMessage());
    }

    @Test
    void updateShouldChangeNameAndCode() {
        service.add(name, code);
        long id = findId(name);
        String newName = name + "改";
        String newCode = code + "U";
        service.update(id, newName, newCode);
        List<Map<String, Object>> list = service.list(newName);
        assertTrue(list.stream().anyMatch(b -> newCode.equals(b.get("building_code"))),
                "修改后应能按新名称/编号查询到");
    }

    @Test
    void deleteShouldRemoveBuilding() {
        service.add(name, code);
        long id = findId(name);
        service.delete(id);
        assertTrue(service.list(name).isEmpty(), "删除后不应再查询到该楼栋");
    }

    @Test
    void deleteBuildingWithOwnersShouldFail() {
        // 种子数据中 1 号楼下存在业主，删除应被拦截（R1-3 关联校验）
        List<Map<String, Object>> buildings = dao.list("1号楼");
        if (buildings.isEmpty()) {
            return; // 无种子数据时跳过
        }
        long id = ((Number) buildings.get(0).get("id")).longValue();
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.delete(id));
        assertEquals("该楼栋下存在业主信息，无法删除", ex.getMessage());
    }

    private long findId(String buildingName) {
        for (Map<String, Object> b : service.list(buildingName)) {
            if (buildingName.equals(b.get("building_name"))) {
                return ((Number) b.get("id")).longValue();
            }
        }
        return -1L;
    }

    private void cleanup() {
        for (Map<String, Object> b : dao.list(name)) {
            if (name.equals(b.get("building_name"))) {
                dao.delete(((Number) b.get("id")).longValue());
            }
        }
    }
}