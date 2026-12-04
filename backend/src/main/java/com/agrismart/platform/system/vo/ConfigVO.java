package com.agrismart.platform.system.vo;

/**
 * 系统参数响应。
 *
 * <p>对应接口设计报告 5.3、5.34。</p>
 */
public record ConfigVO(
    String configKey,
    String configValue,
    String description,
    String updatedAt
) {
}
