package com.community.registry.ai.service;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 自然语言查询解析结果（R6-2，B1 尤哲希）。
 * 由 {@link NlQueryParser} 解析自然语言后产出，供 {@code AccessRecordAiDao} 组装只读查询。
 */
public class QuerySpec {

    /** 进入时间下限（含）。 */
    public LocalDateTime startTime;

    /** 进入时间上限（含）。 */
    public LocalDateTime endTime;

    /** 一天内的起始时刻过滤（如「晚上8点后」→ 20:00:00）。 */
    public LocalTime timeAfter;

    /** 一天内的结束时刻过滤（如「晚上8点到10点」→ 22:00:00）。 */
    public LocalTime timeBefore;

    /** 人员类型：0 非业主 / 1 业主 / null 不区分。 */
    public Integer isOwner;

    /** 原始查询语句，用于回显。 */
    public String original;

    /** 解析后的中文描述，用于前端展示「系统理解了什么」。 */
    public String description;

    /** 解析模式：llm 在线大模型 / keyword 离线关键词。 */
    public String mode = "keyword";
}