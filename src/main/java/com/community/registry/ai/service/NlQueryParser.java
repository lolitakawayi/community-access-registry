package com.community.registry.ai.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 自然语言查询解析器（R6-2，B1 尤哲希）。
 *
 * 说明：本类为「离线关键词规则解析」，在无法联网使用大模型时作为兜底，
 * 覆盖 R6-2 示例「上周晚上8点后所有外来人员记录」及常见变体（昨天 / 本周 / 最近N天 / 业主 / 非业主 / 时间区间等）。
 * 解析结果为 {@link QuerySpec}，由 {@code AccessRecordAiDao} 组装成只读 SQL。
 * 联网时优先由 {@link LlmQueryParser} 调用大模型解析，失败后再回退到本类。
 */
public final class NlQueryParser {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // 「晚上8点后」「晚8点以后」「下午3点之后」等
    private static final Pattern AFTER_HOUR = Pattern.compile(
            "(晚上|晚|下午|中午|上午|早上|凌晨)?\\s*(\\d{1,2})\\s*点\\s*(?:以后|之后|后)");
    // 「20:00后」「20：00以后」
    private static final Pattern AFTER_CLOCK = Pattern.compile(
            "(\\d{1,2})[:：](\\d{2})\\s*(?:以后|之后|后)");
    // 「晚上8点到10点」「8点到10点」
    private static final Pattern RANGE_HOUR = Pattern.compile(
            "(晚上|晚|下午|中午|上午|早上)?\\s*(\\d{1,2})\\s*点\\s*到\\s*(\\d{1,2})\\s*点");
    // 「最近3天」「最近7天」
    private static final Pattern RECENT_DAYS = Pattern.compile("最近\\s*(\\d{1,3})\\s*天");

    private NlQueryParser() {
    }

    public static QuerySpec parse(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("请输入要查询的自然语言，例如：上周晚上8点后所有外来人员记录");
        }
        String text = query.trim();
        QuerySpec spec = new QuerySpec();
        spec.original = text;
        spec.mode = "keyword";

        // 1) 人员类型
        if (containsAny(text, "外来人员", "外来", "非业主", "访客")) {
            spec.isOwner = 0;
        } else if (text.contains("业主")) {
            spec.isOwner = 1;
        }

        // 2) 日期范围
        resolveDateRange(text, spec);

        // 3) 一天内的时刻过滤
        resolveTimeOfDay(text, spec);

        // 4) 生成可读描述
        spec.description = buildDescription(spec);
        return spec;
    }

    private static void resolveDateRange(String text, QuerySpec spec) {
        LocalDate today = LocalDate.now();
        if (text.contains("上周")) {
            LocalDate monday = today.with(DayOfWeek.MONDAY).minusWeeks(1);
            spec.startTime = monday.atStartOfDay();
            spec.endTime = monday.plusDays(6).atTime(LocalTime.MAX);
        } else if (text.contains("本周") || text.contains("这周")) {
            LocalDate monday = today.with(DayOfWeek.MONDAY);
            spec.startTime = monday.atStartOfDay();
            spec.endTime = LocalDateTime.now();
        } else if (text.contains("今天") || text.contains("今日")) {
            spec.startTime = today.atStartOfDay();
            spec.endTime = LocalDateTime.now();
        } else if (text.contains("昨天") || text.contains("昨日")) {
            LocalDate y = today.minusDays(1);
            spec.startTime = y.atStartOfDay();
            spec.endTime = y.atTime(LocalTime.MAX);
        } else if (text.contains("本月") || text.contains("这个月")) {
            spec.startTime = today.withDayOfMonth(1).atStartOfDay();
            spec.endTime = LocalDateTime.now();
        } else if (text.contains("上月") || text.contains("上个月")) {
            LocalDate first = today.withDayOfMonth(1).minusMonths(1);
            spec.startTime = first.atStartOfDay();
            spec.endTime = first.withDayOfMonth(first.lengthOfMonth()).atTime(LocalTime.MAX);
        } else {
            Matcher recent = RECENT_DAYS.matcher(text);
            if (recent.find()) {
                int days = Integer.parseInt(recent.group(1));
                spec.startTime = today.minusDays(days).atStartOfDay();
                spec.endTime = LocalDateTime.now();
            }
        }
    }

    private static void resolveTimeOfDay(String text, QuerySpec spec) {
        Matcher range = RANGE_HOUR.matcher(text);
        if (range.find()) {
            String period = range.group(1);
            int from = to24Hour(Integer.parseInt(range.group(2)), period);
            int to = to24Hour(Integer.parseInt(range.group(3)), period);
            spec.timeAfter = LocalTime.of(from, 0);
            spec.timeBefore = LocalTime.of(to, 0);
            return;
        }
        Matcher afterHour = AFTER_HOUR.matcher(text);
        if (afterHour.find()) {
            int hour = to24Hour(Integer.parseInt(afterHour.group(2)), afterHour.group(1));
            spec.timeAfter = LocalTime.of(hour, 0);
            return;
        }
        Matcher afterClock = AFTER_CLOCK.matcher(text);
        if (afterClock.find()) {
            spec.timeAfter = LocalTime.of(Integer.parseInt(afterClock.group(1)),
                    Integer.parseInt(afterClock.group(2)));
        }
    }

    /** 将「晚上/下午/中午」等时段描述换算为 24 小时制。 */
    private static int to24Hour(int hour, String period) {
        if (period == null) {
            return hour;
        }
        switch (period) {
            case "晚上":
            case "晚":
            case "下午":
            case "中午":
                return hour < 12 ? hour + 12 : hour;
            default:
                return hour;
        }
    }

    private static String buildDescription(QuerySpec spec) {
        StringBuilder sb = new StringBuilder();
        if (spec.startTime != null || spec.endTime != null) {
            sb.append("时间范围：");
            sb.append(spec.startTime == null ? "不限" : spec.startTime.format(DTF));
            sb.append(" 至 ");
            sb.append(spec.endTime == null ? "不限" : spec.endTime.format(DTF));
        } else {
            sb.append("时间范围：不限");
        }
        if (spec.timeAfter != null || spec.timeBefore != null) {
            sb.append("；进入时刻：");
            sb.append(spec.timeAfter == null ? "不限" : spec.timeAfter + " 后");
            if (spec.timeBefore != null) {
                sb.append(" 且 ").append(spec.timeBefore).append(" 前");
            }
        }
        if (spec.isOwner != null) {
            sb.append("；人员类型：").append(spec.isOwner == 1 ? "业主" : "非业主（外来人员）");
        } else {
            sb.append("；人员类型：不限");
        }
        return sb.toString();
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