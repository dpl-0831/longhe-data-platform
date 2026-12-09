package com.agrismart.platform.trace.vo;

import java.util.List;

/**
 * 扫码页展示配置。
 *
 * <p>对应 trace_config：show_items 为扫码页需要展示的字段集合。</p>
 *
 * @param batchNo   批次号
 * @param showItems 展示项
 * @param updatedAt 更新时间
 */
public record TraceConfigVO(
    String batchNo,
    List<String> showItems,
    String updatedAt
) {
}
