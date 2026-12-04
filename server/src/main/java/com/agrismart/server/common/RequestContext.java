package com.agrismart.server.common;

/**
 * 请求级上下文：保存 requestId，供统一响应使用。
 */
public final class RequestContext {

    private static final ThreadLocal<String> REQUEST_ID = new ThreadLocal<>();

    private RequestContext() {
    }

    public static void set(String requestId) {
        REQUEST_ID.set(requestId);
    }

    public static String get() {
        String value = REQUEST_ID.get();
        return value == null ? "" : value;
    }

    public static void clear() {
        REQUEST_ID.remove();
    }
}
