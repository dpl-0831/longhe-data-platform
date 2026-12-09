package com.agrismart.platform.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 告警处理请求。
 *
 * @param opinion 处理意见
 * @param result  处理结果：已解决/误报/需现场维修
 */
public record AlertHandleRequest(
    @NotBlank(message = "处理意见不能为空")
    @Size(max = 500, message = "处理意见不能超过 500 字")
    String opinion,

    @NotBlank(message = "处理结果不能为空")
    @Size(max = 30, message = "处理结果不能超过 30 字")
    String result
) {
}
