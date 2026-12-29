package com.community.registry.ai.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 基于大模型的自然语言查询解析（R6 在线增强）。
 *
 * 联网时把自然语言交给大模型解析为结构化 JSON 并映射为 {@link QuerySpec}；
 * 解析失败（离线 / 网络异常 / 返回非法 JSON）时返回 null，由调用方回退到
 * {@link NlQueryParser} 的离线关键词规则。
 */
public final class LlmQueryParser {

    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private LlmQueryParser() {
    }

    /** 尝试用大模型解析，失败（未启用/离线/异常/非法 JSON）返回 null。 */
    public static QuerySpec tryParse(String query) {
        if (!LlmClient.isEnabled() || !LlmClient.isReachable() || query == null || query.isBlank()) {
            return null;
        }
        try {
            String content = LlmClient.chat(systemPrompt(), query);
            JsonObject json = extractJson(content);
            if (json == null) {
                return null;
            }
            QuerySpec spec = new QuerySpec();
            spec.original = query.trim();
            spec.startTime = parseDateTime(json, "startTime");
            spec.endTime = parseDateTime(json, "endTime");
            spec.timeAfter = parseTime(json, "timeAfter");
            spec.timeBefore = parseTime(json, "timeBefore");
            spec.isOwner = parseOwner(json);
            spec.description = description(json);
            spec.mode = "llm";
            return spec;
        } catch (Exception e) {
            return null;
        }
    }

    private static String systemPrompt() {
        return "你是小区进出记录查询系统的自然语言解析器。"
                + "今天是 " + LocalDate.now() + "。"
                + "请把用户的中文查询语句解析成一个 JSON 对象，字段如下："
                + "startTime（进入时间下限，格式 yyyy-MM-dd HH:mm:ss，无限制填 null）、"
                + "endTime（进入时间上限，格式 yyyy-MM-dd HH:mm:ss，无限制填 null）、"
                + "timeAfter（一天内进入时刻下限，格式 HH:mm:ss，无限制填 null，例如「晚上8点后」填 20:00:00）、"
                + "timeBefore（一天内进入时刻上限，格式 HH:mm:ss，无限制填 null）、"
                + "isOwner（1 表示业主，0 表示非业主/外来人员/访客，不区分填 null）、"
                + "description（用一句中文简述你理解出的查询条件）。"
                + "只输出 JSON，不要输出任何多余文字。";
    }

    private static JsonObject extractJson(String content) {
        if (content == null) {
            return null;
        }
        String text = content.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end < start) {
            return null;
        }
        try {
            return JsonParser.parseString(text.substring(start, end + 1)).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    private static LocalDateTime parseDateTime(JsonObject json, String key) {
        String s = str(json, key);
        if (s == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(s, DATETIME);
        } catch (Exception ignore) {
            // 尝试 ISO 格式
        }
        try {
            return LocalDateTime.parse(s.replace('T', ' '), DATETIME);
        } catch (Exception ignore) {
            // 尝试仅日期格式
        }
        if (s.length() >= 10) {
            try {
                return LocalDate.parse(s.substring(0, 10)).atStartOfDay();
            } catch (Exception ignore) {
                // 无法解析
            }
        }
        return null;
    }

    private static LocalTime parseTime(JsonObject json, String key) {
        String s = str(json, key);
        if (s == null) {
            return null;
        }
        try {
            return LocalTime.parse(s);
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer parseOwner(JsonObject json) {
        if (json.get("isOwner") == null || json.get("isOwner").isJsonNull()) {
            return null;
        }
        try {
            return json.get("isOwner").getAsInt();
        } catch (Exception e) {
            return null;
        }
    }

    private static String description(JsonObject json) {
        String d = str(json, "description");
        return (d == null || d.isBlank()) ? "已通过大模型理解你的查询条件" : d;
    }

    private static String str(JsonObject json, String key) {
        if (json.get(key) == null || json.get(key).isJsonNull()) {
            return null;
        }
        String v = json.get(key).getAsString();
        if (v == null || v.isBlank() || "null".equalsIgnoreCase(v)) {
            return null;
        }
        return v.trim();
    }
}