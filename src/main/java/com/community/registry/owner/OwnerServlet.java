package com.community.registry.owner;

import com.community.registry.common.web.BaseServlet;
import com.community.registry.common.web.JsonResult;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 业主注册确认与修改（R2-1 / R2-2 / R2-3）。
 *
 * <p>URL（对应契约前缀 /owner/，接口统一挂在 /owner/api/ 下，避免与静态页面 /owner/index.html 冲突）：
 * <ul>
 *   <li>GET  /owner/api/buildings —— 加载楼栋下拉数据（只读 building 表）</li>
 *   <li>POST /owner/api/verify    —— 用姓名 + 身份证号 + 楼栋校验原始业主信息（R2-2）</li>
 *   <li>POST /owner/api/confirm   —— 校验通过后仅修改手机号 / 门牌号 / 进入密码（R2-2，R2-3）</li>
 * </ul>
 */
@WebServlet("/owner/api/*")
public class OwnerServlet extends BaseServlet {

    private final OwnerDao ownerDao = new OwnerDao();
    private final BuildingDao buildingDao = new BuildingDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getPathInfo();
        if ("/buildings".equals(action)) {
            writeJson(resp, JsonResult.ok(buildingDao.list()));
        } else {
            writeJson(resp, JsonResult.fail("未知操作"));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String action = req.getPathInfo();
        if ("/verify".equals(action)) {
            verify(req, resp);
        } else if ("/confirm".equals(action)) {
            confirm(req, resp);
        } else {
            writeJson(resp, JsonResult.fail("未知操作"));
        }
    }

    private void verify(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String name = req.getParameter("name");
        String idCard = req.getParameter("idCard");
        String buildingId = req.getParameter("buildingId");
        if (isEmpty(name) || isEmpty(idCard) || isEmpty(buildingId)) {
            writeJson(resp, JsonResult.fail("姓名、身份证号、楼栋信息不能为空"));
            return;
        }
        Long bid = toLong(buildingId);
        if (bid == null) {
            writeJson(resp, JsonResult.fail("楼栋信息不正确"));
            return;
        }
        Owner owner = ownerDao.findByInfo(name.trim(), idCard.trim(), bid);
        if (owner == null) {
            writeJson(resp, JsonResult.fail("验证失败，请检查姓名、身份证号和楼栋信息"));
            return;
        }
        owner.setPassword(null);
        writeJson(resp, JsonResult.ok(owner));
    }

    private void confirm(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String name = req.getParameter("name");
        String idCard = req.getParameter("idCard");
        String buildingId = req.getParameter("buildingId");
        String phone = req.getParameter("phone");
        String roomNo = req.getParameter("roomNo");
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");
        if (isEmpty(name) || isEmpty(idCard) || isEmpty(buildingId)) {
            writeJson(resp, JsonResult.fail("姓名、身份证号、楼栋信息不能为空"));
            return;
        }
        if (isEmpty(phone) || isEmpty(roomNo) || isEmpty(password) || isEmpty(confirmPassword)) {
            writeJson(resp, JsonResult.fail("手机号、门牌号、进入密码、确认密码不能为空"));
            return;
        }
        if (!isMobile(phone.trim())) {
            writeJson(resp, JsonResult.fail("手机号格式不正确，请输入11位手机号"));
            return;
        }
        if (!isSixDigitPassword(password)) {
            writeJson(resp, JsonResult.fail("进入密码需为6位数字"));
            return;
        }
        if (!password.equals(confirmPassword)) {
            writeJson(resp, JsonResult.fail("两次输入的密码不一致，请重新确认"));
            return;
        }
        if (roomNo.trim().length() > 50) {
            writeJson(resp, JsonResult.fail("门牌号长度不能超过50个字符"));
            return;
        }
        Long bid = toLong(buildingId);
        if (bid == null) {
            writeJson(resp, JsonResult.fail("楼栋信息不正确"));
            return;
        }
        Owner owner = ownerDao.findByInfo(name.trim(), idCard.trim(), bid);
        if (owner == null) {
            writeJson(resp, JsonResult.fail("身份验证失败，无法修改信息"));
            return;
        }
        boolean alreadyConfirmed = owner.getConfirmed() != null && owner.getConfirmed() == 1;
        int rows = ownerDao.confirm(owner.getId(), phone.trim(), roomNo.trim(), password);
        if (rows > 0) {
            writeJson(resp, JsonResult.ok(alreadyConfirmed ? "信息修改成功" : "信息确认成功"));
        } else {
            writeJson(resp, JsonResult.fail("信息修改失败，请稍后重试"));
        }
    }

    private static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static boolean isMobile(String s) {
        return s != null && s.matches("1[3-9]\\d{9}");
    }

    private static boolean isSixDigitPassword(String s) {
        return s != null && s.matches("\\d{6}");
    }

    private static Long toLong(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}