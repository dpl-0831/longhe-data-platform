package com.agrismart.platform.system.vo;

/**
 * 重置密码响应。
 *
 * <p>对应接口设计报告 5.32：返回临时密码，首次登录强制修改。</p>
 */
public record ResetPasswordVO(
    long id,
    String username,
    String tempPassword,
    boolean forceChange
) {
}
