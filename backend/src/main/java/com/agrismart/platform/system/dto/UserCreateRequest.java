package com.agrismart.platform.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 新增系统用户请求。
 *
 * <p>对应接口设计报告 5.13：用户名唯一，密码不少于 6 位，手机号为 11 位数字，
 * 角色仅允许超级管理员、园区主管、普通农户、监管人员。</p>
 */
public record UserCreateRequest(
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名不能超过50个字符")
    @Pattern(regexp = "^\\S+$", message = "用户名不能包含空格")
    String username,

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 50, message = "密码长度须为6-50位")
    String password,

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名不能超过50个字符")
    String name,

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1\\d{10}$", message = "手机号须为11位数字")
    String phone,

    @NotEmpty(message = "角色不能为空")
    List<@NotBlank(message = "角色名称不能为空") String> roles,

    Boolean enabled
) {
}
