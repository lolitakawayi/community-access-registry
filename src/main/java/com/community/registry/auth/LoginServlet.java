package com.community.registry.auth;

import com.community.registry.common.util.PasswordUtil;
import com.community.registry.common.web.AuthFilter;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 管理员登录（R4-1）：账号 + 密码（SHA-256 比对）+ 优盘模拟优盾校验。
 * 登录成功后把管理员账号写入会话键 AuthFilter.SESSION_ADMIN，供后台其他模块复用。
 */
@WebServlet(urlPatterns = "/auth/login")
public class LoginServlet extends BaseServlet {

    private final AdminAuthDao adminAuthDao = new AdminAuthDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");

        JsonObject body = readJsonBody(req);
        String username = pick(body, req, "username");
        String password = pick(body, req, "password");
        String usbKey = pick(body, req, "usbKey");

        if (isBlank(username) || isBlank(password)) {
            writeJson(resp, JsonResult.fail("请输入管理员账号和密码"));
            return;
        }
        if (isBlank(usbKey)) {
            writeJson(resp, JsonResult.fail("请选择优盾文件（优盘中的 usbkey.txt）"));
            return;
        }

        try {
            Map<String, Object> admin = adminAuthDao.findByUsername(username.trim());
            if (admin == null) {
                writeJson(resp, JsonResult.fail("账号或密码错误"));
                return;
            }

            String storedPassword = String.valueOf(admin.get("password"));
            String storedUsbKey = String.valueOf(admin.get("usb_key"));

            if (!storedPassword.equalsIgnoreCase(PasswordUtil.sha256(password))) {
                writeJson(resp, JsonResult.fail("账号或密码错误"));
                return;
            }

            if (!usbKeyMatches(usbKey, storedUsbKey)) {
                writeJson(resp, JsonResult.fail("优盾校验失败：优盘文件内容不正确"));
                return;
            }

            HttpSession session = req.getSession(true);
            session.setAttribute(AuthFilter.SESSION_ADMIN, admin.get("username"));

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("username", admin.get("username"));
            writeJson(resp, JsonResult.ok(data, "登录成功"));
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail(JsonResult.SERVER_ERROR, "登录异常：" + e.getMessage()));
        }
    }

    /** 优盾文件内容校验：整段内容相等，或文件中任意一行与库中 usb_key 相等。 */
    static boolean usbKeyMatches(String raw, String stored) {
        if (raw == null || stored == null) {
            return false;
        }
        String s = stored.trim();
        if (s.isEmpty()) {
            return false;
        }
        if (raw.trim().equals(s)) {
            return true;
        }
        for (String line : raw.split("\\r?\\n")) {
            if (line.trim().equals(s)) {
                return true;
            }
        }
        return false;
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
