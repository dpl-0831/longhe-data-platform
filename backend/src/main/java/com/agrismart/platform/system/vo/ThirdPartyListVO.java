package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 第三方配置列表响应。
 *
 * <p>查询参数见接口设计报告 3.3（keyword、type）。</p>
 */
public record ThirdPartyListVO(long total, List<ThirdPartyVO> records) {
}
