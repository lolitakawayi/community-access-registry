package com.community.registry.owner;

/**
 * 小区楼宇信息实体（对应 R1-2 小区楼宇信息表，R2 业主注册确认时只读加载楼栋下拉数据）。
 */
public class Building {

    private Long id;
    private String buildingName;
    private String buildingCode;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getBuildingName() {
        return buildingName;
    }

    public void setBuildingName(String buildingName) {
        this.buildingName = buildingName;
    }

    public String getBuildingCode() {
        return buildingCode;
    }

    public void setBuildingCode(String buildingCode) {
        this.buildingCode = buildingCode;
    }
}