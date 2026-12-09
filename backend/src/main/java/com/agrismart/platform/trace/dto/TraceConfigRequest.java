package com.agrismart.platform.trace.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 扫码页展示配置请求。
 *
 * @param showItems 展示项集合，至少一项
 */
public record TraceConfigRequest(
    @NotEmpty(message = "展示项不能为空")
    @Size(max = 20, message = "展示项最多 20 项")
    List<@Size(max = 50, message = "单个展示项不能超过 50 字") String> showItems
) {
}
