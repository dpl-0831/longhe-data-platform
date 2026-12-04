package com.agrismart.platform.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 编辑系统用户请求。
 *
 * <p>对应接口设计报告 5.32：用户名不可修改，允许调整姓名、手机号、角色与启停状态。</p>
 */
public record UserUpdateRequest(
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
