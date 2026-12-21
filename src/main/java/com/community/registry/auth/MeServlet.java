package com.community.registry.auth;

import com.community.registry.common.web.AuthFilter;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** 当前登录管理员信息（供前端回填顶栏显示）。 */
@WebServlet(urlPatterns = "/auth/me")
public class MeServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        Object admin = session == null ? null : session.getAttribute(AuthFilter.SESSION_ADMIN);
        if (admin == null) {
            writeJson(resp, new JsonResult(JsonResult.UNAUTHORIZED, "未登录或会话已失效", null));
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("username", admin);
        writeJson(resp, JsonResult.ok(data));
    }
}
