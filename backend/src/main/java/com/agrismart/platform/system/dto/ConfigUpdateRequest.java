package com.agrismart.platform.system.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 系统参数修改请求。
 *
 * <p>对应接口设计报告 5.3：参数键由数据库预置，仅允许修改参数值与说明。</p>
 */
public record ConfigUpdateRequest(
    @NotBlank(message = "参数值不能为空")
    String configValue,

    String description
) {
}
