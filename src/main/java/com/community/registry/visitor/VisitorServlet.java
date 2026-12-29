package com.community.registry.visitor;

import com.community.registry.ai.service.LlmReasonClassifier;
import com.community.registry.ai.service.ReasonClassifier;
import com.community.registry.common.util.PasswordUtil;
import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 访客来访登记（R3-1）。
 *
 * <p>URL（对应契约前缀 /visitor/，接口统一挂在 /visitor/api/ 下，避免与静态页面 /visitor/index.html 冲突）：
 * <ul>
 *   <li>POST /visitor/api/register —— 录入姓名 / 身份证号 / 手机号 / 来访事由，
 *       生成 8 位含大小写字母与数字的密码，保证唯一性（R3-1）。</li>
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

        List<String> errors = new ArrayList<>();
        if (isEmpty(name)) {
            errors.add("请填写姓名");
        }
        if (isEmpty(idCard)) {
            errors.add("请填写身份证号");
        } else if (!isIdCard(idCard.trim())) {
            errors.add("身份证号格式不正确，请输入18位身份证号");
        }
        if (isEmpty(phone)) {
            errors.add("请填写手机号");
        } else if (!isMobile(phone.trim())) {
            errors.add("手机号格式不正确，请输入11位手机号");
        }
        if (isEmpty(reason)) {
            errors.add("请填写来访事由");
        }
        if (!errors.isEmpty()) {
            writeJson(resp, JsonResult.fail(String.join("；", errors)));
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
        // R6-1 来访事由自动归类：联网时优先大模型，离线或失败时回退关键词规则，便于后续按类别统计
        String category = LlmReasonClassifier.tryClassify(reason.trim());
        if (category == null) {
            category = ReasonClassifier.classify(reason.trim());
        }
        v.setCategory(category);
        v.setPassword(password);

        if (visitorDao.insert(v) > 0) {
            writeJson(resp, JsonResult.ok(password));
        } else {
            writeJson(resp, JsonResult.fail("登记失败，请稍后重试"));
        }
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** 身份证号格式校验：18 位，前 17 位数字，末位为数字或 X（大小写均可）。 */
    private static boolean isIdCard(String s) {
        return s != null && s.matches("\\d{17}[\\dXx]");
    }

    /** 手机号格式校验：11 位，以 1 开头、第二位为 3-9。 */
    private static boolean isMobile(String s) {
        return s != null && s.matches("1[3-9]\\d{9}");
    }
}