package com.agrismart.platform.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 修改密码请求体。
 *
 * <p>对应接口设计报告 5.18：原密码必填，新密码不少于 6 位；
 * 修改成功后当前令牌立即失效，需重新登录。</p>
 *
 * @param oldPassword 原密码
 * @param newPassword 新密码
 */
public record ChangePasswordRequest(

    @NotBlank(message = "原密码不能为空")
    String oldPassword,

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, message = "新密码长度不能少于6位")
    String newPassword
) {
}
