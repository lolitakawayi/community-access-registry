package com.community.registry.ai.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 来访事由自动归类单元测试（R6-1，TC-15）。
 * 覆盖 R6-1 列举的探亲 / 家政 / 快递 / 维修等类别，以及未命中规则的兜底归类。
 */
class ReasonClassifierTest {

    @Test
    void classifyVisitReason() {
        assertEquals("探亲", ReasonClassifier.classify("探望父母"));
        assertEquals("探亲", ReasonClassifier.classify("回家看家人"));
    }

    @Test
    void classifyHousekeeping() {
        assertEquals("家政", ReasonClassifier.classify("上门保洁"));
        assertEquals("家政", ReasonClassifier.classify("请钟点工打扫卫生"));
    }

    @Test
    void classifyDelivery() {
        assertEquals("快递", ReasonClassifier.classify("送快递包裹"));
        assertEquals("快递", ReasonClassifier.classify("外卖配送"));
    }

    @Test
    void classifyRepair() {
        assertEquals("维修", ReasonClassifier.classify("维修厨房水管"));
        assertEquals("维修", ReasonClassifier.classify("上门安装空调"));
    }

    @Test
    void classifyFallback() {
        assertEquals("其他", ReasonClassifier.classify("随便逛逛"));
        assertEquals("其他", ReasonClassifier.classify(null));
        assertEquals("其他", ReasonClassifier.classify("   "));
    }
}