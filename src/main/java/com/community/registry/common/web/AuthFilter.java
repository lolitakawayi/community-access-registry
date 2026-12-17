package com.community.registry.common.web;

import com.community.registry.common.constant.UrlPrefix;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * 后台登录拦截器骨架（阶段一地基公共组件，对应集成点 I1）。
 *
 * 规则：
 *   1) 仅保护后台受保护前缀（管理员功能 / 查询导出 / AI），未登录访问时拦截；
 *   2) 门禁 /gate/、业主 /owner/、访客 /visitor/、登录 /auth/ 一律放行（I5 独立入口不接后台登录态）；
 *   3) 优盾 + 登录的具体实现由 B3（牟山松）在 /auth/ 下完成，登录成功后向会话写入
 *      {@link AuthFilter#SESSION_ADMIN}，本过滤器只读取该标记，不重复实现登录。
 */
public class AuthFilter implements Filter {

    /** 会话中保存已登录管理员账号的键（由 B3 登录成功后写入）。 */
    public static final String SESSION_ADMIN = "LOGIN_ADMIN";

    /** 受保护前缀：管理员功能 / 查询导出 / AI。 */
    private static final List<String> PROTECTED_PREFIXES = Arrays.asList(
            UrlPrefix.ADMIN, UrlPrefix.QUERY, UrlPrefix.AI);

    /** 未登录时跳转的登录页（B3 在 /auth/ 下实现）。 */
    private static final String LOGIN_PAGE = UrlPrefix.AUTH + "login.html";

    @Override
    public void init(FilterConfig filterConfig) {
        // 无初始化配置
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;

        String path = request.getRequestURI().substring(request.getContextPath().length());

        boolean needLogin = PROTECTED_PREFIXES.stream().anyMatch(path::startsWith);
        if (needLogin) {
            HttpSession session = request.getSession(false);
            Object admin = (session == null) ? null : session.getAttribute(SESSION_ADMIN);
            if (admin == null) {
                if (isAjax(request)) {
                    // AJAX 请求返回 401 JSON，便于前端统一跳转
                    response.setContentType("application/json");
                    response.setCharacterEncoding("UTF-8");
                    response.getWriter().write(
                            new JsonResult(JsonResult.UNAUTHORIZED, "未登录或会话已失效", null).toJson());
                } else {
                    response.sendRedirect(request.getContextPath() + LOGIN_PAGE);
                }
                return;
            }
        }
        chain.doFilter(req, resp);
    }

    private boolean isAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"));
    }

    @Override
    public void destroy() {
        // 无资源释放
    }
}