package com.agrismart.platform.alert.vo;

import java.util.Map;

/**
 * 告警统计。
 *
 * <p>供告警中心总览与工作台卡片使用：按状态汇总、当日新增数与按等级分布。</p>
 *
 * @param total       告警总数
 * @param unhandled   未处理数
 * @param dispatched  已派单数
 * @param processing  处理中数
 * @param archived    已归档数
 * @param today       今日新增数
 * @param byLevel     等级分布（info/serious/urgent → 数量）
 */
public record AlertStatsVO(
    long total,
    long unhandled,
    long dispatched,
    long processing,
    long archived,
    long today,
    Map<String, Long> byLevel
) {
}
