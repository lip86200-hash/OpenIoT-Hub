package io.openiot.common.result;

import lombok.Getter;

@Getter
public enum ErrorCode {

    SUCCESS(0, "ok"),
    BAD_REQUEST(40000, "请求参数错误"),
    UNAUTHORIZED(40100, "未认证或令牌已过期"),
    FORBIDDEN(40300, "无权执行该操作"),
    NOT_FOUND(40400, "资源不存在"),
    CONFLICT(40900, "数据冲突或重复"),
    DEVICE_DISABLED(40301, "设备已被禁用"),
    DEVICE_AUTH_FAILED(40101, "设备认证失败"),
    INTERNAL_ERROR(50000, "系统内部异常");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
