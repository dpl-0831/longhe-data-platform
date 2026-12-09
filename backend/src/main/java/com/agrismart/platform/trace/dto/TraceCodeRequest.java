package com.agrismart.platform.trace.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 溯源码生成请求。
 *
 * @param batchNo 批次号
 * @param count   生成数量，1–10
 */
public record TraceCodeRequest(
    @NotBlank(message = "批次号不能为空")
    @Size(max = 30, message = "批次号不能超过 30 字")
    String batchNo,

    @NotNull(message = "生成数量不能为空")
    @Min(value = 1, message = "生成数量至少为 1")
    @Max(value = 10, message = "生成数量最多为 10")
    Integer count
) {
}
