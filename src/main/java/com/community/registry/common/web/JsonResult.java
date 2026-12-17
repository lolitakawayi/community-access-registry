package com.community.registry.common.web;

import com.google.gson.Gson;

/**
 * 统一 JSON 响应结构（阶段一地基契约 5.4）：{ code, message, data }。
 * code 约定：0 成功；1 业务失败；401 未登录；403 无权限；500 服务器错误。
 */
public class JsonResult {

    public static final int SUCCESS = 0;
    public static final int ERROR = 1;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int SERVER_ERROR = 500;

    private final int code;
    private final String message;
    private final Object data;

    public JsonResult(int code, String message, Object data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static JsonResult ok() {
        return new JsonResult(SUCCESS, "操作成功", null);
    }

    public static JsonResult ok(Object data) {
        return new JsonResult(SUCCESS, "操作成功", data);
    }

    public static JsonResult ok(Object data, String message) {
        return new JsonResult(SUCCESS, message, data);
    }

    public static JsonResult fail(String message) {
        return new JsonResult(ERROR, message, null);
    }

    public static JsonResult fail(int code, String message) {
        return new JsonResult(code, message, null);
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public Object getData() {
        return data;
    }

    public String toJson() {
        return new Gson().toJson(this);
    }
}