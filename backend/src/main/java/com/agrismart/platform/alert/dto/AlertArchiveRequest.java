package com.agrismart.platform.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 告警归档请求。
 *
 * @param result 处理结果：已解决/误报/需现场维修
 */
public record AlertArchiveRequest(
    @NotBlank(message = "处理结果不能为空")
    @Size(max = 30, message = "处理结果不能超过 30 字")
    String result
) {
}
