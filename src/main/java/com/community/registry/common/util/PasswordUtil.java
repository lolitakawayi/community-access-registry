package com.community.registry.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * 密码工具类（阶段一地基公共组件，对应集成点 I3）。
 *
 * 说明：
 *   - {@link #generateVisitorPassword()} 生成 8 位访客密码，含大写字母、小写字母、数字（R3-1 原文）。
 *     唯一性与超时失效的「业务判定」由 B2（张绪鑫）基于 visitor 表实现，本工具只负责生成。
 *   - {@link #sha256(String)} 用于管理员密码的存储与校验（R4-1，B3 登录时同法哈希比对）。
 */
public final class PasswordUtil {

    /** 去除易混淆字符（0/O、1/l/I）后的大小写字母与数字，仍满足「含大小写字母、数字」要求。 */
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghjkmnpqrstuvwxyz";
    private static final String DIGIT = "23456789";
    private static final String ALL = UPPER + LOWER + DIGIT;

    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordUtil() {
    }

    /** 生成 8 位访客密码（含大写字母、小写字母、数字，R3-1 原文）。 */
    public static String generateVisitorPassword() {
        StringBuilder sb = new StringBuilder(8);
        // 保证三类字符至少各出现一次
        sb.append(UPPER.charAt(RANDOM.nextInt(UPPER.length())));
        sb.append(LOWER.charAt(RANDOM.nextInt(LOWER.length())));
        sb.append(DIGIT.charAt(RANDOM.nextInt(DIGIT.length())));
        for (int i = 3; i < 8; i++) {
            sb.append(ALL.charAt(RANDOM.nextInt(ALL.length())));
        }
        // 洗牌，打散前三位固定格式
        char[] chars = sb.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }

    /** 计算 SHA-256 十六进制摘要（管理员密码存储/校验）。 */
    public static String sha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 计算失败", e);
        }
    }
}