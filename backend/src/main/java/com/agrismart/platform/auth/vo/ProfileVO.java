package com.agrismart.platform.auth.vo;

import java.util.List;

/**
 * 个人资料响应。
 *
 * <p>对应接口设计报告 5.5，字段名与报告保持一致；parks/plots 为管辖园区与
 * 名下地块，当前按 null 表示不限。</p>
 *
 * @param id       用户 id
 * @param username 登录账号
 * @param nickname 昵称
 * @param avatar   头像 URL
 * @param role     角色编码
 * @param phone    手机号
 * @param email    邮箱
 * @param dept     所属部门
 * @param intro    个人简介
 * @param lastLogin 最近登录时间，无记录时为 null
 * @param parks    管辖园区，null 为全部
 * @param plots    名下地块，null 为不限
 */
public record ProfileVO(
    Long id,
    String username,
    String nickname,
    String avatar,
    String role,
    String phone,
    String email,
    String dept,
    String intro,
    String lastLogin,
    List<String> parks,
    List<String> plots
) {
}
