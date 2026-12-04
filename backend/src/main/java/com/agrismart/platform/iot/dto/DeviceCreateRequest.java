package com.agrismart.platform.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 新增设备请求。
 *
 * <p>对应接口设计报告 5.10：name 必填且不超过 15 字符，mac 必填且为
 * XX:XX:XX:XX:XX:XX 格式，type 必填（环境传感器/灌溉设备/安防设备/执行设备），
 * greenhouse 必填。</p>
 */
public record DeviceCreateRequest(
    @NotBlank(message = "设备名称不能为空")
    @Size(max = 15, message = "设备名称不能超过15个字符")
    String name,

    @NotBlank(message = "MAC 地址不能为空")
    @Pattern(regexp = "^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$",
        message = "MAC 地址格式不正确")
    String mac,

    @NotBlank(message = "设备类型不能为空")
    String type,

    @NotBlank(message = "所属大棚不能为空")
    String greenhouse
) {
}
