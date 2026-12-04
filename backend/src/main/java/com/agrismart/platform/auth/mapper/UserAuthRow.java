package com.agrismart.platform.auth.mapper;

/**
 * 登录校验所需的用户数据行。
 *
 * @param id           用户 id
 * @param username     登录账号
 * @param passwordHash BCrypt 密码哈希（禁止明文）
 * @param name         姓名 / 昵称
 * @param avatar       头像 URL
 * @param enabled      是否启用
 * @param roleCode     角色编码，未分配角色时为 null
 */
public record UserAuthRow(
    long id,
    String username,
    String passwordHash,
    String name,
    String avatar,
    boolean enabled,
    String roleCode
) {
}
