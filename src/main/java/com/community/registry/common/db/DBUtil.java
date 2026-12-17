package com.community.registry.common.db;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * JDBC 连接工具类（阶段一地基公共组件）。
 * 读取 classpath 下的 db.properties（模板见 db.properties.example，真实口令禁止入库）。
 */
public final class DBUtil {

    private static final String URL;
    private static final String USERNAME;
    private static final String PASSWORD;

    static {
        Properties props = new Properties();
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new IllegalStateException("未找到 db.properties，请复制 src/main/resources/db.properties.example 为 db.properties 并填写本地配置");
            }
            props.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError("加载 db.properties 失败：" + e.getMessage());
        }
        URL = props.getProperty("jdbc.url");
        USERNAME = props.getProperty("jdbc.username");
        PASSWORD = props.getProperty("jdbc.password");
        try {
            Class.forName(props.getProperty("jdbc.driver", "com.mysql.cj.jdbc.Driver"));
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("数据库驱动加载失败：" + e.getMessage());
        }
    }

    private DBUtil() {
    }

    /** 获取一个新的数据库连接（调用方负责关闭）。 */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }

    /** 批量安全关闭资源，忽略关闭异常。 */
    public static void close(AutoCloseable... resources) {
        if (resources == null) {
            return;
        }
        for (AutoCloseable r : resources) {
            if (r != null) {
                try {
                    r.close();
                } catch (Exception ignored) {
                    // 忽略关闭异常
                }
            }
        }
    }
}