package com.agrismart.platform.iot.vo;

import java.util.List;

/**
 * 设备分组与联动策略详情响应。
 *
 * <p>对应接口设计报告 5.11：返回分组归属信息、包含的设备编号与联动策略。</p>
 */
public record DeviceGroupDetailVO(
    String id,
    String name,
    String park,
    String greenhouse,
    List<String> deviceIds,
    Strategy strategy
) {

  /**
   * 联动策略。
   *
   * @param id         策略编号（如 STR-01）
   * @param name       策略名称
   * @param metric     触发指标（中文）
   * @param op         比较符
   * @param threshold  阈值
   * @param action     执行动作（中文）
   * @param enabled    是否启用
   * @param updatedAt  更新时间
   * @param updatedBy  更新人
   */
  public record Strategy(
      String id,
      String name,
      String metric,
      String op,
      Double threshold,
      String action,
      boolean enabled,
      String updatedAt,
      String updatedBy
  ) {
  }
}
