package com.community.registry.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 地基冒烟测试：验证密码工具可用，同时为阶段二各成员自测提供 JUnit 链路样板。
 */
class PasswordUtilTest {

    @Test
    void visitorPasswordIs8CharsAndContainsUpperLowerDigit() {
        for (int i = 0; i < 1000; i++) {
            String pwd = PasswordUtil.generateVisitorPassword();
            assertEquals(8, pwd.length(), "访客密码必须为 8 位");
            assertTrue(pwd.matches(".*[A-Z].*"), "必须含大写字母");
            assertTrue(pwd.matches(".*[a-z].*"), "必须含小写字母");
            assertTrue(pwd.matches(".*\\d.*"), "必须含数字");
        }
    }

    @Test
    void sha256IsStableAnd64HexChars() {
        String h1 = PasswordUtil.sha256("admin123");
        String h2 = PasswordUtil.sha256("admin123");
        assertEquals(h1, h2, "相同输入摘要应一致");
        assertEquals(64, h1.length(), "SHA-256 应为 64 位十六进制");
    }
}