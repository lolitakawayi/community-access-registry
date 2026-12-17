package com.community.registry.common.constant;

/**
 * Servlet URL 前缀规范（阶段一地基契约 5.3）。
 * 各分支只允许在分配给自己的前缀下新增 Servlet/页面，禁止跨前缀占用（对应 4.4 冲突预防）。
 */
public final class UrlPrefix {

    private UrlPrefix() {
    }

    /** 管理员登录 + 优盾验证（R4-1，B3 牟山松） */
    public static final String AUTH = "/auth/";

    /** 管理员功能：楼栋 / 业主初始化（R1，B1 尤哲希） */
    public static final String ADMIN = "/admin/";

    /** AI 功能：事由归类 / 自然语言查询（R6，B1 尤哲希） */
    public static final String AI = "/ai/";

    /** 业主注册确认与修改（R2，B2 张绪鑫） */
    public static final String OWNER = "/owner/";

    /** 访客来访登记（R3，B2 张绪鑫） */
    public static final String VISITOR = "/visitor/";

    /** 独立门禁入口（R5，B3 牟山松，集成点 I5，不接后台登录态） */
    public static final String GATE = "/gate/";

    /** 小区进出人员状态查询 + Excel 导出（R4-2，B3 牟山松） */
    public static final String QUERY = "/query/";
}