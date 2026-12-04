package com.agrismart.platform.monitor.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 云台控制请求。
 *
 * <p>对应接口设计报告 5.23：direction 仅支持 up/down/left/right，speed 取 1–8。</p>
 */
public record PtzRequest(
    @NotBlank(message = "云台方向不能为空")
    @Pattern(regexp = "^(up|down|left|right)$", message = "云台方向仅支持 up/down/left/right")
    String direction,

    @NotNull(message = "云台速度不能为空")
    @Min(value = 1, message = "云台速度取值范围为1-8")
    @Max(value = 8, message = "云台速度取值范围为1-8")
    Integer speed
) {
}
