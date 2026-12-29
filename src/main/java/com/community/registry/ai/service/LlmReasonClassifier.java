package com.community.registry.ai.service;

/**
 * 基于大模型的来访事由归类（R6 在线增强）。
 *
 * 联网时把来访事由交给大模型归入固定类别；失败（离线 / 网络异常 / 返回无法识别）
 * 时返回 null，由调用方回退到 {@link ReasonClassifier} 的离线关键词规则。
 */
public final class LlmReasonClassifier {

    private LlmReasonClassifier() {
    }

    /** 尝试用大模型归类，失败（未启用/离线/异常/结果无法识别）返回 null。 */
    public static String tryClassify(String reason) {
        if (!LlmClient.isEnabled() || !LlmClient.isReachable() || reason == null || reason.isBlank()) {
            return null;
        }
        try {
            String system = "你是小区访客来访事由归类器。"
                    + "请把用户给出的来访事由归入以下类别之一：探亲、家政、快递、维修、其他。"
                    + "只输出类别名称，不要输出任何多余文字。";
            String content = LlmClient.chat(system, reason).trim();
            for (String category : ReasonClassifier.CATEGORIES) {
                if (content.contains(category)) {
                    return category;
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}