package com.agrismart.platform.auth.vo;

/**
 * 修改密码响应。
 *
 * @param forceReLogin 是否需要重新登录，固定为 true
 * @param updatedAt    修改时间
 */
public record PasswordChangeVO(
    boolean forceReLogin,
    String updatedAt
) {
}
