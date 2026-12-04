package com.agrismart.platform.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 编辑设备请求。
 *
 * <p>对应接口设计报告 5.27：允许修改名称、类型、所属大棚与 MAC 地址。</p>
 */
public record DeviceUpdateRequest(
    @NotBlank(message = "设备名称不能为空")
    @Size(max = 15, message = "设备名称不能超过15个字符")
    String name,

    @NotBlank(message = "MAC 地址不能为空")
    @Pattern(regexp = "^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$",
        message = "MAC 地址格式不正确")
    String mac,

    @NotBlank(message = "设备类型不能为空")
    @Size(max = 20, message = "设备类型不能超过20个字符")
    String type,

    @NotBlank(message = "所属大棚不能为空")
    String greenhouse
) {
}
