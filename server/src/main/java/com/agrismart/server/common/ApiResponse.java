package com.agrismart.server.common;

import java.time.Instant;

/**
 * 统一响应结构：code=0 表示成功，非 0 表示业务失败。
 */
public record ApiResponse<T>(int code, String message, T data, String timestamp, String requestId) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data, Instant.now().toString(), RequestContext.get());
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(0, message, data, Instant.now().toString(), RequestContext.get());
    }

    public static ApiResponse<Void> fail(int code, String message) {
        return new ApiResponse<>(code, message, null, Instant.now().toString(), RequestContext.get());
    }
}
