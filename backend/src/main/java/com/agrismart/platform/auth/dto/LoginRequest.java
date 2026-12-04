package com.agrismart.platform.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 登录请求体。
 *
 * <p>字段与校验规则对应接口设计报告 5.1：
 * username 必填、1-15 字符且不能含空格；password 必填、不少于 6 位。</p>
 *
 * @param username 登录用户名
 * @param password 登录密码（明文仅在本次请求内使用，不落库、不写日志）
 */
public record LoginRequest(

    @NotBlank(message = "用户名不能为空")
    @Size(max = 15, message = "用户名长度须为1-15个字符")
    @Pattern(regexp = "^\\S*$", message = "用户名不能包含空格")
    String username,

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码长度不能少于6位")
    String password
) {
}
