package com.agrismart.platform.system.vo;

/**
 * 第三方配置响应。
 *
 * <p>对应接口设计报告 5.17：appSecret 统一返回脱敏值。</p>
 */
public record ThirdPartyVO(
    long id,
    String name,
    String type,
    String appKey,
    String appSecret,
    String endpoint,
    boolean enabled,
    String updatedAt
) {
}
