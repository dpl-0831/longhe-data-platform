package com.agrismart.platform.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 设备远程控制请求。
 *
 * <p>对应接口设计报告 5.2：action 取 start/stop/restart，reason 为可选说明。</p>
 */
public record DeviceCommandRequest(
    @NotBlank(message = "控制指令不能为空")
    String action,

    @Size(max = 200, message = "操作原因不能超过200个字符")
    String reason
) {
}
