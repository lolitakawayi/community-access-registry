package com.community.registry.ai.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 大模型 HTTP 客户端（R6 在线增强）。
 *
 * 复用 JDK 自带的 {@link HttpClient} 调用 OpenAI 兼容的聊天接口，
 * 支持免密钥的免费公开端点（如 Pollinations）与需要 Key 的稳定模型（如 DeepSeek），
 * 不引入任何第三方 HTTP 框架，符合技术栈冻结约定。
 * 联网探测与对话请求失败时抛出异常，由调用方回退到离线关键词规则。
 */
public final class LlmClient {

    /** 联网探测超时（毫秒），用于离线时快速回退到关键词规则。 */
    private static final long PROBE_TIMEOUT_MS = 3000L;

    private static final AiConfig CONFIG = AiConfig.load();

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(CONFIG.getTimeoutMs()))
            .build();

    private static final HttpClient PROBE_HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(PROBE_TIMEOUT_MS))
            .build();

    private static final Gson GSON = new Gson();

    private LlmClient() {
    }

    /** 是否已启用大模型。 */
    public static boolean isEnabled() {
        return CONFIG.isLlmEnabled();
    }

    /** 是否联网（能到达大模型服务）。探测失败视为离线。 */
    public static boolean isReachable() {
        try {
            HttpRequest probe = HttpRequest.newBuilder()
                    .uri(URI.create(CONFIG.getBaseUrl()))
                    .timeout(Duration.ofMillis(PROBE_TIMEOUT_MS))
                    .GET()
                    .build();
            PROBE_HTTP.send(probe, HttpResponse.BodyHandlers.discarding());
            return true;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    /** 单轮对话，返回模型文本回复。 */
    public static String chat(String system, String user) throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        if (CONFIG.getModel() != null && !CONFIG.getModel().isBlank()) {
            body.addProperty("model", CONFIG.getModel());
        }
        body.addProperty("temperature", 0);
        body.addProperty("stream", false);

        JsonArray messages = new JsonArray();
        messages.add(role("system", system));
        messages.add(role("user", user));
        body.add("messages", messages);

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(CONFIG.getChatUrl()))
                .timeout(Duration.ofMillis(CONFIG.getTimeoutMs()))
                .header("Content-Type", "application/json");
        if (CONFIG.getApiKey() != null && !CONFIG.getApiKey().isBlank()) {
            builder.header("Authorization", "Bearer " + CONFIG.getApiKey());
        }
        HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body))).build();

        HttpResponse<String> resp = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() != 200) {
            throw new IOException("大模型返回状态码 " + resp.statusCode());
        }
        JsonObject root = GSON.fromJson(resp.body(), JsonObject.class);
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IOException("大模型返回结果为空");
        }
        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        return message.get("content").getAsString();
    }

    private static JsonObject role(String role, String content) {
        JsonObject obj = new JsonObject();
        obj.addProperty("role", role);
        obj.addProperty("content", content);
        return obj;
    }
}