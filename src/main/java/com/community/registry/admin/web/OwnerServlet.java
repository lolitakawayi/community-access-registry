package com.community.registry.admin.web;

import com.community.registry.admin.service.BuildingService;
import com.community.registry.admin.service.OwnerService;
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
import java.util.Map;

/**
 * 业主信息管理 Servlet（R1-5，B1 尤哲希）。
 * URL 前缀 /admin/owner，统一返回 { code, message, data }（契约 5.4）。
 * 新增业主仅接收姓名 / 所属楼宇 / 身份证号（R1-5 原文），密码由服务层统一初始化 123456。
 */
@WebServlet("/admin/owner")
public class OwnerServlet extends BaseServlet {

    private final OwnerService service = new OwnerService();
    private final BuildingService buildingService = new BuildingService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if ("list".equals(action)) {
            writeJson(resp, JsonResult.ok(service.list(req.getParameter("keyword"))));
        } else if ("buildings".equals(action)) {
            // 供新增/修改业主时下拉选择所属楼栋
            writeJson(resp, JsonResult.ok(buildingService.list(null)));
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
                case "add" -> {
                    service.add(str(body, "name"), str(body, "idCard"), lng(body, "buildingId", -1L));
                    writeJson(resp, JsonResult.ok(null, "新增成功，初始进入密码为 123456"));
                }
                case "update" -> {
                    service.update(lng(body, "id", -1L), str(body, "name"), str(body, "idCard"),
                            lng(body, "buildingId", -1L), str(body, "phone"), str(body, "roomNo"),
                            str(body, "password"));
                    writeJson(resp, JsonResult.ok(null, "修改成功"));
                }
                case "delete" -> {
                    service.delete(lng(body, "id", -1L));
                    writeJson(resp, JsonResult.ok(null, "删除成功"));
                }
                default -> writeJson(resp, JsonResult.fail("不支持的操作"));
            }
        } catch (IllegalArgumentException e) {
            writeJson(resp, JsonResult.fail(e.getMessage()));
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail(JsonResult.SERVER_ERROR, "服务器错误：" + e.getMessage()));
        }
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

    private long lng(Map<String, Object> map, String key, long def) {
        Object v = map.get(key);
        if (v == null) {
            return def;
        }
        // Gson 会把 JSON 数字解析为 Double（如 58 -> 58.0），直接转 long 避免出现 "58.0" 无法解析的问题
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) {
            return def;
        }
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }
}