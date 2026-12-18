package com.community.registry.gate;

import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 独立门禁进出登记接口（R5-2 / R5-3）。
 * 业主：姓名 + 密码（须已完成确认，未确认前初始密码不可用）
 * 非业主：只输入访客密码（须在有效期内）
 */
@WebServlet(urlPatterns = "/gate/access")
public class GateServlet extends BaseServlet {

    private final GateDao gateDao = new GateDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        JsonObject body = readJsonBody(req);

        String action = pick(body, req, "action");
        String role = pick(body, req, "role");
        String name = pick(body, req, "name");
        String password = pick(body, req, "password");

        try {
            if (isBlank(action) || (!"enter".equals(action) && !"leave".equals(action))) {
                writeJson(resp, JsonResult.fail("操作类型不正确"));
                return;
            }
            if (isBlank(role) || (!"owner".equals(role) && !"visitor".equals(role))) {
                writeJson(resp, JsonResult.fail("身份类型不正确"));
                return;
            }

            String personName;
            String idCard;
            String phone;
            int isOwner;

            if ("owner".equals(role)) {
                if (isBlank(name) || isBlank(password)) {
                    writeJson(resp, JsonResult.fail("请输入业主姓名和密码"));
                    return;
                }
                List<Map<String, Object>> owners = gateDao.findOwnersByName(name.trim());
                if (owners.isEmpty()) {
                    writeJson(resp, JsonResult.fail("业主姓名不存在"));
                    return;
                }
                Map<String, Object> chosen = null;
                boolean hasUnconfirmed = false;
                for (Map<String, Object> o : owners) {
                    boolean confirmed = truthy(o.get("confirmed"));
                    if (!confirmed) {
                        hasUnconfirmed = true;
                        continue;
                    }
                    if (password.equals(String.valueOf(o.get("password")))) {
                        chosen = o;
                        break;
                    }
                }
                if (chosen == null) {
                    if (hasUnconfirmed) {
                        writeJson(resp, JsonResult.fail("该业主尚未完成信息确认，确认前不能使用初始密码进入小区"));
                    } else {
                        writeJson(resp, JsonResult.fail("密码错误"));
                    }
                    return;
                }
                personName = String.valueOf(chosen.get("name"));
                idCard = String.valueOf(chosen.get("id_card"));
                phone = chosen.get("phone") == null ? null : String.valueOf(chosen.get("phone"));
                isOwner = 1;
            } else {
                if (isBlank(password)) {
                    writeJson(resp, JsonResult.fail("请输入访客密码"));
                    return;
                }
                Map<String, Object> visitor = gateDao.findVisitorByPassword(password.trim());
                if (visitor == null) {
                    writeJson(resp, JsonResult.fail("访客密码不存在"));
                    return;
                }
                Timestamp now = new Timestamp(System.currentTimeMillis());
                Timestamp start = toTimestamp(visitor.get("visit_start"));
                Timestamp end = toTimestamp(visitor.get("visit_end"));
                if (start != null && now.before(start)) {
                    writeJson(resp, JsonResult.fail("访客密码尚未到生效时间"));
                    return;
                }
                if (end != null && now.after(end)) {
                    writeJson(resp, JsonResult.fail("访客密码已过期"));
                    return;
                }
                personName = String.valueOf(visitor.get("name"));
                idCard = String.valueOf(visitor.get("id_card"));
                phone = visitor.get("phone") == null ? null : String.valueOf(visitor.get("phone"));
                isOwner = 0;
            }

            Map<String, Object> open = gateDao.findOpenRecord(personName, isOwner, idCard);

            if ("enter".equals(action)) {
                if (open != null) {
                    writeJson(resp, JsonResult.fail("该人员已有未离场的进入记录，请先登记离开"));
                    return;
                }
                gateDao.insertEnter(personName, isOwner, idCard, phone);
                Map<String, Object> created = gateDao.findOpenRecord(personName, isOwner, idCard);
                long id = ((Number) created.get("id")).longValue();
                Map<String, Object> record = gateDao.findRecordById(id);
                writeJson(resp, JsonResult.ok(makeData(record, action), "门已经打开，已登记进入"));
            } else {
                if (open == null) {
                    writeJson(resp, JsonResult.fail("未找到未离场的进入记录，无法登记离开"));
                    return;
                }
                long id = ((Number) open.get("id")).longValue();
                gateDao.markLeave(id);
                Map<String, Object> record = gateDao.findRecordById(id);
                writeJson(resp, JsonResult.ok(makeData(record, action), "门已经打开，已登记离开"));
            }
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail(JsonResult.SERVER_ERROR, "门禁登记异常：" + e.getMessage()));
        }
    }

    private static Map<String, Object> makeData(Map<String, Object> record, String action) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("record", record);
        data.put("action", action);
        data.put("doorOpened", true);
        return data;
    }

    private static Timestamp toTimestamp(Object v) {
        if (v == null) {
            return null;
        }
        if (v instanceof Timestamp) {
            return (Timestamp) v;
        }
        if (v instanceof java.time.LocalDateTime) {
            return Timestamp.valueOf((java.time.LocalDateTime) v);
        }
        if (v instanceof java.util.Date) {
            return new Timestamp(((java.util.Date) v).getTime());
        }
        String s = String.valueOf(v).trim();
        try {
            return Timestamp.valueOf(s);
        } catch (IllegalArgumentException e) {
            return Timestamp.valueOf(java.time.LocalDateTime.parse(s));
        }
    }

    private static boolean truthy(Object v) {
        if (v == null) {
            return false;
        }
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue() != 0;
        }
        String s = String.valueOf(v);
        return "1".equals(s) || "true".equalsIgnoreCase(s);
    }

    private static JsonObject readJsonBody(HttpServletRequest req) {
        try {
            String ct = req.getContentType();
            if (ct != null && ct.toLowerCase().contains("application/json")) {
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[1024];
                int n;
                while ((n = req.getReader().read(buf)) != -1) {
                    sb.append(buf, 0, n);
                }
                if (sb.length() > 0) {
                    return JsonParser.parseString(sb.toString()).getAsJsonObject();
                }
            }
        } catch (Exception ignored) {
            // 非 JSON 请求体时回退到表单参数
        }
        return new JsonObject();
    }

    private static String pick(JsonObject body, HttpServletRequest req, String key) {
        if (body.has(key) && !body.get(key).isJsonNull()) {
            try {
                return body.get(key).getAsString();
            } catch (Exception ignored) {
                return null;
            }
        }
        return req.getParameter(key);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
