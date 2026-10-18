package com.course.c202312010708.coursedesign.utils;


import java.util.HashMap;

/**
 * 返回数据封装类
 */
public class Result extends HashMap<String, Object> {
    private static final long serialVersionUID = 1L;

    public Result() {
        put("code", 0);
        put("msg", "success");
    }

    public static Result error() {
        return error(500, "未知异常，请联系管理员");
    }

    public static Result error(String msg) {
        return error(500, msg);
    }

    public static Result error(int code, String msg) {
        Result r = new Result();
        r.put("code", code);
        r.put("msg", msg);
        return r;
    }

    public static Result ok(String msg) {
        Result r = new Result();
        r.put("msg", msg);
        return r;
    }


    /**
     * 将负载放入 {@code data} 字段。注意：不要增加 {@code ok(Map)} 重载 —— {@code HashMap}
     * 会匹配到 Map 重载并被错误地 {@code putAll} 到根级，导致前端读不到 {@code data.assessment_id}。
     */
    public static Result ok(Object obj) {
        Result r = new Result();
        r.put("data", obj);
        return r;
    }

    public static Result ok() {
        return new Result();
    }

    public static Result success(Object data) {
        Result r = new Result();
        r.put("code", 0);
        r.put("msg", "success");
        r.put("data", data);
        return r;
    }

    public Result put(String key, Object value) {
        super.put(key, value);
        return this;
    }
}
