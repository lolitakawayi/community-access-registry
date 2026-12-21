package com.community.registry.query;

import com.community.registry.common.util.ExcelExportUtil;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** 查询结果导出 Excel（R4-2：三种查询每次都可导出当前查询结果）。 */
@WebServlet(urlPatterns = "/query/export")
public class ExportServlet extends BaseServlet {

    private final AccessQueryDao queryDao = new AccessQueryDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String name = req.getParameter("name");
        String start = req.getParameter("start");
        String end = req.getParameter("end");

        List<Map<String, Object>> records;
        try {
            records = queryDao.search(name, start, end);
        } catch (Exception e) {
            writeJson(resp, JsonResult.fail("导出失败：" + e.getMessage()));
            return;
        }

        List<String> headers = Arrays.asList(
                "序号", "姓名", "是否业主", "身份证号", "手机号", "进入时间", "离开时间");
        List<List<Object>> rows = new ArrayList<>();
        int idx = 1;
        for (Map<String, Object> r : records) {
            Object isOwner = r.get("isOwner");
            boolean owner = isOwner != null && String.valueOf(isOwner).equals("1");
            rows.add(Arrays.asList(
                    idx++,
                    nullToEmpty(r.get("name")),
                    owner ? "业主" : "非业主",
                    nullToEmpty(r.get("idCard")),
                    nullToEmpty(r.get("phone")),
                    nullToEmpty(r.get("enterTime")),
                    r.get("leaveTime") == null ? "未离开" : r.get("leaveTime")));
        }

        String fileName = "进出记录.xlsx";
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        resp.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        resp.setHeader("Content-Disposition",
                "attachment; filename=\"access_records.xlsx\"; filename*=UTF-8''" + encoded);
        try {
            ExcelExportUtil.export("进出记录", headers, rows, resp.getOutputStream());
        } catch (IOException e) {
            throw e;
        }
    }

    private static Object nullToEmpty(Object v) {
        return v == null ? "" : v;
    }
}
