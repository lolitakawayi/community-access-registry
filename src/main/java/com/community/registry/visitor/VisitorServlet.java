package com.community.registry.visitor;

import com.community.registry.ai.service.ReasonClassifier;
import com.community.registry.common.util.PasswordUtil;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 访客来访登记（R3-1）。
 *
 * <p>URL（对应契约前缀 /visitor/，接口统一挂在 /visitor/api/ 下，避免与静态页面 /visitor/index.html 冲突）：
 * <ul>
 *   <li>POST /visitor/api/register —— 录入姓名 / 身份证号 / 手机号 / 来访事由 / 时间范围，
 *       生成 8 位含大小写字母与数字的密码，保证唯一性，超出时间范围后失效（R3-1）。</li>
 * </ul>
 */
@WebServlet("/visitor/api/*")
public class VisitorServlet extends BaseServlet {

    private final VisitorDao visitorDao = new VisitorDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getPathInfo();
        if ("/register".equals(action)) {
            register(req, resp);
        } else {
            writeJson(resp, JsonResult.fail("未知操作"));
        }
    }

    private void register(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String name = req.getParameter("name");
        String idCard = req.getParameter("idCard");
        String phone = req.getParameter("phone");
        String reason = req.getParameter("reason");
        String startTime = formatDateTime(req.getParameter("startTime"));
        String endTime = formatDateTime(req.getParameter("endTime"));

        if (isEmpty(name) || isEmpty(idCard) || isEmpty(phone) || isEmpty(reason)) {
            writeJson(resp, JsonResult.fail("请完整填写姓名、身份证号、手机号、来访事由"));
            return;
        }
        if (startTime == null || endTime == null) {
            writeJson(resp, JsonResult.fail("请选择来访时间范围"));
            return;
        }
        if (startTime.compareTo(endTime) >= 0) {
            writeJson(resp, JsonResult.fail("来访结束时间必须晚于开始时间"));
            return;
        }

        String password;
        do {
            password = PasswordUtil.generateVisitorPassword();
        } while (visitorDao.existsPassword(password));

        Visitor v = new Visitor();
        v.setName(name.trim());
        v.setIdCard(idCard.trim());
        v.setPhone(phone.trim());
        v.setReason(reason.trim());
        // R6-1 来访事由自动归类：登记时即按关键词规则归入固定类别，便于后续按类别统计
        v.setCategory(ReasonClassifier.classify(reason.trim()));
        v.setVisitStart(startTime);
        v.setVisitEnd(endTime);
        v.setPassword(password);

        if (visitorDao.insert(v) > 0) {
            writeJson(resp, JsonResult.ok(password));
        } else {
            writeJson(resp, JsonResult.fail("登记失败，请稍后重试"));
        }
    }

    /** 将 datetime-local 的 "yyyy-MM-ddTHH:mm" 规范化为 "yyyy-MM-dd HH:mm:ss"。 */
    private static String formatDateTime(String input) {
        if (input == null || input.trim().isEmpty()) {
            return null;
        }
        String s = input.trim().replace("T", " ");
        if (s.length() == 16) {
            s = s + ":00";
        }
        return s;
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }
}