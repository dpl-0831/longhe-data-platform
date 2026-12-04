package com.agrismart.platform.system.vo;

import java.util.List;

/**
 * 系统参数列表响应。
 *
 * <p>对应接口设计报告 5.34。</p>
 */
public record ConfigListVO(long total, List<ConfigVO> records) {
}
