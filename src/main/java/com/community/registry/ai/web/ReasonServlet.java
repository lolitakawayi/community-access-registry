package com.community.registry.ai.web;

import com.community.registry.ai.dao.VisitorAiDao;
import com.community.registry.ai.service.LlmReasonClassifier;
import com.community.registry.ai.service.ReasonClassifier;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 来访事由自动归类 Servlet（R6-1，B1 尤哲希）。
 * URL 前缀 /ai/reason，提供：单条事由归类、批量回填未归类记录、按类别统计访客数据。
 */
@WebServlet("/ai/reason")
public class ReasonServlet extends BaseServlet {

    private final VisitorAiDao dao = new VisitorAiDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if ("statistics".equals(action)) {
            writeJson(resp, JsonResult.ok(dao.statistics()));
        } else if ("list".equals(action)) {
            writeJson(resp, JsonResult.ok(dao.list()));
        } else {
            writeJson(resp, JsonResult.fail("不支持的查询操作"));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        Map<String, Object> body = readJson(req);
        String action = str(body, "action");
        try {
            switch (action == null ? "" : action) {
                case "classify" -> {
                    String reason = str(body, "reason");
                    // 联网时优先大模型归类，离线或归类失败时回退到离线关键词规则
                    String category = LlmReasonClassifier.tryClassify(reason); // 大模型归类
                    String mode = "llm";
                    if (category == null) {
                        category = ReasonClassifier.classify(reason);
                        mode = "keyword";
                    }
                    Map<String, Object> data = new HashMap<>();
                    data.put("reason", reason);
                    data.put("category", category);
                    data.put("mode", mode);
                    writeJson(resp, JsonResult.ok(data));
                }
                case "backfill" -> {
                    int updated = backfill();
                    Map<String, Object> data = new HashMap<>();
                    data.put("updated", updated);
                    writeJson(resp, JsonResult.ok(data, "已归类 " + updated + " 条访客事由"));
                }
                default -> writeJson(resp, JsonResult.fail("不支持的操作"));
            }
        } catch (IllegalArgumentException e) {
            writeJson(resp, JsonResult.fail(e.getMessage()));
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail(JsonResult.SERVER_ERROR, "服务器错误：" + e.getMessage()));
        }
    }

    /** 对 visitor 表中未归类的记录逐条归类并回填 category。
     *  批量回填统一走离线关键词规则，保证大批量场景下快速、确定地完成。 */
    private int backfill() {
        List<Map<String, Object>> rows = dao.listUnclassified();
        int updated = 0;
        for (Map<String, Object> row : rows) {
            long id = ((Number) row.get("id")).longValue();
            String reason = row.get("reason") == null ? "" : String.valueOf(row.get("reason"));
            dao.updateCategory(id, ReasonClassifier.classify(reason));
            updated++;
        }
        return updated;
    }

    private Map<String, Object> readJson(HttpServletRequest req) throws IOException {
        String body = new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        if (body == null || body.isBlank()) {
            return new HashMap<>();
        }
        Type type = new TypeToken<Map<String, Object>>() {
        }.getType();
        Map<String, Object> map = new Gson().fromJson(body, type);
        return map == null ? new HashMap<>() : map;
    }

    private String str(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v == null ? null : String.valueOf(v);
    }
}