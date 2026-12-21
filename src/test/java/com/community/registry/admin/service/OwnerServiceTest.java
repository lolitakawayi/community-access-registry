package com.community.registry.admin.service;

import com.community.registry.admin.dao.BuildingDao;
import com.community.registry.admin.dao.OwnerDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 业主信息初始化单元测试（R1-5，TC-4/TC-5）。
 * 覆盖：新增业主仅姓名/所属楼宇/身份证号、初始密码 123456、身份证号唯一性、楼栋存在性校验。
 */
class OwnerServiceTest {

    private static final AtomicLong SEQ = new AtomicLong(100000000000000000L);

    private final OwnerService service = new OwnerService();
    private final BuildingService buildingService = new BuildingService();
    private final OwnerDao ownerDao = new OwnerDao();
    private final BuildingDao buildingDao = new BuildingDao();

    private String buildingName;
    private String buildingCode;
    private long buildingId;
    private String idCard;

    @BeforeEach
    void setUp() {
        String suffix = String.valueOf(System.currentTimeMillis() % 1000000);
        buildingName = "业主测试楼" + suffix;
        buildingCode = "O" + suffix;
        buildingService.add(buildingName, buildingCode);
        buildingId = findBuildingId(buildingName);
        idCard = String.valueOf(SEQ.incrementAndGet());
    }

    @AfterEach
    void tearDown() {
        // 先删业主（外键），再删测试楼栋
        for (Map<String, Object> o : ownerDao.list(idCard)) {
            ownerDao.delete(((Number) o.get("id")).longValue());
        }
        for (Map<String, Object> b : buildingDao.list(buildingName)) {
            buildingDao.delete(((Number) b.get("id")).longValue());
        }
    }

    @Test
    void addOwnerShouldInitPasswordAndNullPhoneRoom() {
        service.add("测试业主", idCard, buildingId);
        Map<String, Object> owner = findOwner(idCard);
        assertEquals("测试业主", owner.get("name"));
        assertEquals("123456", owner.get("password"), "新增业主初始密码应统一为 123456");
        assertNull(owner.get("phone"), "新增业主不应有手机号");
        assertNull(owner.get("room_no"), "新增业主不应有门牌号");
        assertEquals(buildingName, owner.get("building_name"));
    }

    @Test
    void addDuplicateIdCardShouldFail() {
        service.add("测试业主", idCard, buildingId);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.add("另一个业主", idCard, buildingId));
        assertEquals("身份证号已存在", ex.getMessage());
    }

    @Test
    void addUnknownBuildingShouldFail() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.add("测试业主", idCard, -999999L));
        assertEquals("所属楼栋不存在", ex.getMessage());
    }

    @Test
    void deleteOwnerShouldRemoveOwner() {
        service.add("测试业主", idCard, buildingId);
        long ownerId = ((Number) findOwner(idCard).get("id")).longValue();
        service.delete(ownerId);
        assertTrue(ownerDao.list(idCard).isEmpty(), "删除后不应再查询到该业主");
    }

    private long findBuildingId(String name) {
        for (Map<String, Object> b : buildingDao.list(name)) {
            if (name.equals(b.get("building_name"))) {
                return ((Number) b.get("id")).longValue();
            }
        }
        throw new IllegalStateException("测试楼栋创建失败");
    }

    private Map<String, Object> findOwner(String idCard) {
        List<Map<String, Object>> list = ownerDao.list(idCard);
        for (Map<String, Object> o : list) {
            if (idCard.equals(o.get("id_card"))) {
                return o;
            }
        }
        throw new AssertionError("未查询到业主：" + idCard);
    }
}