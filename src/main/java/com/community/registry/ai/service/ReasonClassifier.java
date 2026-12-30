package com.community.registry.ai.service;

/**
 * 来访事由自动归类器（R6-1，B1 尤哲希）。
 *
 * 说明：本类为「离线关键词规则引擎」，在无法联网使用大模型时作为兜底，
 * 输出固定类别（探亲 / 家政 / 快递 / 维修 / 其他），满足 R6-1「来访事由 → 自动归类 → 便于按类别统计」
 * 的验收口径；归类逻辑收敛在 {@link #classify(String)} 单方法内。
 * 联网时优先由 {@link LlmReasonClassifier} 调用大模型归类，失败后再回退到本类。
 */
public final class ReasonClassifier {

    /** 固定类别集合（R6-1 原文列举：探亲、家政、快递、维修等）。 */
    public static final String[] CATEGORIES = {"探亲", "家政", "快递", "维修", "其他"};

    private ReasonClassifier() {
    }

    /** 对来访事由进行自动归类，未命中任何规则时归入「其他」。 */
    public static String classify(String reason) {
        String r = reason == null ? "" : reason.trim();
        if (r.isEmpty()) {
            return "其他";
        }
        if (containsAny(r, "探亲", "探望", "探访", "看望", "拜访", "父母", "家人", "亲戚", "回家", "团聚")) {
            return "探亲";
        }
        if (containsAny(r, "家政", "保洁", "打扫", "清洁", "钟点工", "保姆", "月嫂", "收纳")) {
            return "家政";
        }
        if (containsAny(r, "快递", "包裹", "送货", "送件", "外卖", "配送", "取件", "物流", "快递员")) {
            return "快递";
        }
        if (containsAny(r, "维修", "修理", "安装", "装修", "水电", "水管", "电路", "空调", "疏通", "师傅")) {
            return "维修";
        }
        return "其他";
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) {
                return true;
            }
        }
        return false;
    }
}