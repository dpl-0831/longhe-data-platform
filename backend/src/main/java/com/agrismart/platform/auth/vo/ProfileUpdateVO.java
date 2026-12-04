package com.agrismart.platform.auth.vo;

/**
 * 更新个人资料响应。
 *
 * @param id        用户 id
 * @param nickname  昵称
 * @param phone     手机号
 * @param email     邮箱
 * @param dept      所属部门
 * @param intro     个人简介
 * @param updatedAt 更新时间
 */
public record ProfileUpdateVO(
    Long id,
    String nickname,
    String phone,
    String email,
    String dept,
    String intro,
    String updatedAt
) {
}
