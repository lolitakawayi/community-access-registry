package com.community.registry.ai.service;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 自然语言查询解析单元测试（R6-2，TC-16）。
 * 覆盖 R6-2 示例「上周晚上8点后所有外来人员记录」及常见时间/人员类型变体。
 */
class NlQueryParserTest {

    @Test
    void parseExampleShouldExtractWeekNightAndVisitor() {
        QuerySpec spec = NlQueryParser.parse("上周晚上8点后所有外来人员记录");
        assertEquals(0, spec.isOwner, "外来人员应解析为非业主");
        assertEquals(LocalTime.of(20, 0), spec.timeAfter, "晚上8点后应解析为 20:00 后");
        assertNotNull(spec.startTime, "上周应解析出时间下限");
        assertNotNull(spec.endTime, "上周应解析出时间上限");
        assertEquals(DayOfWeek.MONDAY, spec.startTime.toLocalDate().getDayOfWeek());
        assertNotNull(spec.description);
    }

    @Test
    void parseYesterdayNightVisitor() {
        QuerySpec spec = NlQueryParser.parse("昨天晚上8点后所有外来人员记录");
        assertEquals(LocalDate.now().minusDays(1), spec.startTime.toLocalDate());
        assertEquals(LocalTime.of(20, 0), spec.timeAfter);
        assertEquals(0, spec.isOwner);
    }

    @Test
    void parseOwnerThisWeek() {
        QuerySpec spec = NlQueryParser.parse("本周所有业主进出记录");
        assertEquals(1, spec.isOwner);
        assertNull(spec.timeAfter, "未指定时刻时不应过滤时刻");
        assertNotNull(spec.startTime);
        assertNotNull(spec.endTime);
    }

    @Test
    void parseRecentDaysAll() {
        QuerySpec spec = NlQueryParser.parse("最近3天所有人员进出记录");
        assertNull(spec.isOwner, "所有人员不应限定人员类型");
        assertEquals(LocalDate.now().minusDays(3), spec.startTime.toLocalDate());
        assertNotNull(spec.endTime);
    }

    @Test
    void parseHourRange() {
        QuerySpec spec = NlQueryParser.parse("晚上8点到10点所有外来人员记录");
        assertEquals(LocalTime.of(20, 0), spec.timeAfter);
        assertEquals(LocalTime.of(22, 0), spec.timeBefore);
    }

    @Test
    void parseEmptyShouldThrow() {
        assertThrows(IllegalArgumentException.class, () -> NlQueryParser.parse("   "));
        assertThrows(IllegalArgumentException.class, () -> NlQueryParser.parse(null));
    }
}