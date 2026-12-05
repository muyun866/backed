package com.example.meeting.common;

/** 统一接口返回；业务错误同时使用对应的 HTTP 状态。 */
public record Result<T>(int code, String message, T data) {
    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "成功", data);
    }

    public static Result<Void> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
