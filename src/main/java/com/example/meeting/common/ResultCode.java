package com.example.meeting.common;

import org.springframework.http.HttpStatus;

public enum ResultCode {
    INVALID_ARGUMENT(400, "参数不合法", HttpStatus.BAD_REQUEST),
    ROOM_UNAVAILABLE(1001, "会议室不存在、已删除或已停用", HttpStatus.NOT_FOUND),
    INVALID_TIME(1002, "预约时间不合法", HttpStatus.BAD_REQUEST),
    CAPACITY_EXCEEDED(1003, "参会人数超过会议室容量", HttpStatus.CONFLICT),
    ROOM_CONFLICT(1004, "该时段会议室已被占用", HttpStatus.CONFLICT),
    EMPLOYEE_CONFLICT(1005, "该员工在该时段已有预约", HttpStatus.CONFLICT),
    BOOKING_NOT_FOUND(1006, "预约不存在", HttpStatus.NOT_FOUND),
    INVALID_STATE(1007, "当前状态或时间不允许该操作", HttpStatus.CONFLICT),
    NOT_OWNER(1008, "只能操作自己的预约", HttpStatus.FORBIDDEN),
    DUPLICATE_ROOM_NO(1009, "会议室门牌号已存在", HttpStatus.CONFLICT),
    INVALID_ACTOR(1010, "员工或管理员不存在或已冻结", HttpStatus.FORBIDDEN),
    ROOM_HAS_BOOKINGS(1011, "会议室存在未结束的有效预约，不能停用、删除或缩小容量", HttpStatus.CONFLICT),
    CONCURRENT_OPERATION(1012, "操作发生并发冲突，请稍后重试", HttpStatus.CONFLICT),
    NOT_FOUND(404, "请求的接口不存在", HttpStatus.NOT_FOUND),
    INTERNAL_ERROR(5000, "系统内部错误", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ResultCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int getCode() { return code; }
    public String getMessage() { return message; }
    public HttpStatus getHttpStatus() { return httpStatus; }
}
