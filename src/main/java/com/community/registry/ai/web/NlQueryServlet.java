package com.community.registry.ai.web;

import com.community.registry.ai.dao.AccessRecordAiDao;
import com.community.registry.ai.service.NlQueryParser;
import com.community.registry.ai.service.QuerySpec;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 自然语言查询 Servlet（R6-2，B1 尤哲希）。
 * URL 前缀 /ai/query，GET 参数 action=query&q=自然语言，解析后返回过滤结果与「系统理解」描述。
 */
@WebServlet("/ai/query")
public class NlQueryServlet extends BaseServlet {

    private final AccessRecordAiDao dao = new AccessRecordAiDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if (!"query".equals(action)) {
            writeJson(resp, JsonResult.fail("不支持的查询操作"));
            return;
        }
        try {
            QuerySpec spec = NlQueryParser.parse(req.getParameter("q"));
            List<Map<String, Object>> rows = dao.query(spec);
            Map<String, Object> data = new HashMap<>();
            data.put("description", spec.description);
            data.put("count", rows.size());
            data.put("rows", rows);
            writeJson(resp, JsonResult.ok(data));
        } catch (IllegalArgumentException e) {
            writeJson(resp, JsonResult.fail(e.getMessage()));
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail(JsonResult.SERVER_ERROR, "服务器错误：" + e.getMessage()));
        }
    }
}