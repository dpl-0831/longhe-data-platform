package com.agrismart.platform.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 更新个人资料请求体。
 *
 * <p>对应接口设计报告 5.6：昵称必填且不能含空格，手机号 11 位，
 * 邮箱为标准格式，所属部门与个人简介可选。</p>
 *
 * @param nickname 昵称（对应 sys_user.name）
 * @param phone    手机号
 * @param email    邮箱
 * @param dept     所属部门
 * @param intro    个人简介
 */
public record UpdateProfileRequest(

    @NotBlank(message = "昵称不能为空")
    @Pattern(regexp = "^\\S+$", message = "昵称不能包含空格")
    @Size(max = 50, message = "昵称长度不能超过50个字符")
    String nickname,

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号须为11位数字")
    String phone,

    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱长度不能超过100个字符")
    String email,

    @Size(max = 100, message = "所属部门不能超过100个字符")
    String dept,

    @Size(max = 500, message = "个人简介不能超过500个字符")
    String intro
) {
}
