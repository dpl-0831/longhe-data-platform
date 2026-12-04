package com.agrismart.platform.auth.dto;

import java.util.List;

/**
 * 登录用户信息。
 *
 * @param id       用户 id
 * @param username 登录账号
 * @param nickname 用户昵称
 * @param avatar   头像 URL，无头像时为空字符串
 * @param role     角色编码：super_admin / park_manager / farmer / regulator
 * @param parks    管辖园区，null 为全部
 * @param plots    名下地块，null 为不限
 */
public record LoginUserVO(
    Long id,
    String username,
    String nickname,
    String avatar,
    String role,
    List<String> parks,
    List<String> plots
) {
}
