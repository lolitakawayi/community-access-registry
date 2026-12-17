package com.community.registry.common.web;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Servlet 基类（阶段一地基公共组件）。
 * 所有业务 Servlet 继承本类，统一以 JSON 输出响应，保持前后端约定一致。
 */
public abstract class BaseServlet extends HttpServlet {

    /** 输出统一 JSON 响应。 */
    protected void writeJson(HttpServletResponse resp, JsonResult result) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(result.toJson());
    }
}