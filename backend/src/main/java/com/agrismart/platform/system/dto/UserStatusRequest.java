package com.agrismart.platform.system.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 用户启停请求。
 *
 * <p>对应接口设计报告 5.32：PUT /system/users/{id}/status，请求体 {"enabled": false}。</p>
 */
public record UserStatusRequest(
    @NotNull(message = "启用状态不能为空")
    Boolean enabled
) {
}
