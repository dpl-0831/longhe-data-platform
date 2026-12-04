package com.agrismart.platform.system.vo;

/**
 * 第三方配置测试连接响应。
 *
 * <p>对应接口设计报告 5.35。</p>
 */
public record ThirdPartyTestVO(
    long id,
    boolean success,
    long latency,
    String message,
    String testedAt
) {
}
