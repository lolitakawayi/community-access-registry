package com.community.registry.ai.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * AI 大模型配置（R6 在线增强）。
 *
 * 读取 classpath 下的 ai.properties（模板见 ai.properties.example）。
 * 支持两类服务：
 *   1) 免密钥的免费公开端点（默认 Pollinations，无需注册、无需 Key）；
 *   2) 需要 Key 的更稳定模型（如 DeepSeek）。
 * 未找到配置或未启用时，按「离线关键词」模式运行，不抛异常，保证功能在离线环境下依然可用。
 */
public final class AiConfig {

    private final boolean llmEnabled;
    private final String baseUrl;
    private final String chatPath;
    private final String apiKey;
    private final String model;
    private final long timeoutMs;

    private AiConfig(boolean llmEnabled, String baseUrl, String chatPath, String apiKey, String model, long timeoutMs) {
        this.llmEnabled = llmEnabled;
        this.baseUrl = baseUrl;
        this.chatPath = chatPath;
        this.apiKey = apiKey;
        this.model = model;
        this.timeoutMs = timeoutMs;
    }

    public static AiConfig load() {
        Properties props = new Properties();
        try (InputStream in = AiConfig.class.getClassLoader().getResourceAsStream("ai.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // 配置读取失败时按默认值处理
        }

        String baseUrl = value(props, "ai.llm.base-url", "https://text.pollinations.ai");
        String chatPath = value(props, "ai.llm.chat-path", "/openai");
        String apiKey = value(props, "ai.llm.api-key", "");
        String model = value(props, "ai.llm.model", "openai");
        long timeoutMs = longValue(props, "ai.llm.timeout-ms", 15000L);

        boolean enabled = Boolean.parseBoolean(props.getProperty("ai.llm.enabled", "false"));
        return new AiConfig(enabled, baseUrl, chatPath, apiKey, model, timeoutMs);
    }

    public boolean isLlmEnabled() {
        return llmEnabled;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getChatPath() {
        return chatPath;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getModel() {
        return model;
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    /** 完整聊天接口地址：baseUrl + chatPath。 */
    public String getChatUrl() {
        String base = baseUrl.replaceAll("/+$", "");
        String path = chatPath == null || chatPath.isBlank() ? "/chat/completions" : chatPath;
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        return base + path;
    }

    private static String value(Properties props, String key, String def) {
        String v = props.getProperty(key);
        return v == null || v.isBlank() ? def : v.trim();
    }

    private static long longValue(Properties props, String key, long def) {
        try {
            return Long.parseLong(props.getProperty(key).trim());
        } catch (Exception e) {
            return def;
        }
    }
}