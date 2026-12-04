package com.agrismart.platform.system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 第三方配置保存请求。
 *
 * <p>对应接口设计报告 5.17：appSecret 仅保存时传入，查询返回脱敏值。</p>
 */
public record ThirdPartyRequest(
    @NotBlank(message = "配置名称不能为空")
    @Size(max = 100, message = "配置名称不能超过100个字符")
    String name,

    @NotBlank(message = "配置类型不能为空")
    @Size(max = 30, message = "配置类型不能超过30个字符")
    String type,

    @Size(max = 100, message = "AppKey 不能超过100个字符")
    String appKey,

    @Size(max = 255, message = "AppSecret 不能超过255个字符")
    String appSecret,

    @Size(max = 255, message = "接口地址不能超过255个字符")
    String endpoint,

    Boolean enabled
) {
}
