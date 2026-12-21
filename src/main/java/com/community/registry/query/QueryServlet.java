package com.community.registry.query;

import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 进出记录查询接口（R4-2）。 */
@WebServlet(urlPatterns = "/query/list")
public class QueryServlet extends BaseServlet {

    private final AccessQueryDao queryDao = new AccessQueryDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String name = req.getParameter("name");
        String start = req.getParameter("start");
        String end = req.getParameter("end");
        try {
            List<Map<String, Object>> records = queryDao.search(name, start, end);
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("total", records.size());
            data.put("records", records);
            writeJson(resp, JsonResult.ok(data));
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail("查询失败：" + e.getMessage()));
        }
    }
}
