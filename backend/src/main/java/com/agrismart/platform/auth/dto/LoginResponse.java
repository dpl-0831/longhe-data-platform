package com.agrismart.platform.auth.dto;

/**
 * 登录响应数据。
 *
 * <p>对应接口设计报告 5.1 响应示例：token、tokenType、expiresIn、user。</p>
 *
 * @param token     访问令牌（JWT）
 * @param tokenType 令牌类型，固定 Bearer
 * @param expiresIn 有效期（秒）
 * @param user      登录用户信息
 */
public record LoginResponse(
    String token,
    String tokenType,
    Integer expiresIn,
    LoginUserVO user
) {
}
