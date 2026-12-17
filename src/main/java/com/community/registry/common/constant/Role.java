package com.community.registry.common.constant;

/**
 * 系统角色常量（对应 R1-1 原文：系统的用户包括三类角色:业主、非业主、管理员）。
 * 仅此三类，不得引入门岗、店主、客户等其他题目角色（铁律二「不增功能」）。
 */
public final class Role {

    private Role() {
    }

    /** 管理员 */
    public static final String ADMIN = "ADMIN";

    /** 业主 */
    public static final String OWNER = "OWNER";

    /** 非业主 */
    public static final String NON_OWNER = "NON_OWNER";
}