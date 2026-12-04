package com.agrismart.platform.iot.vo;

import java.util.List;

/**
 * 设备分组列表响应。
 *
 * <p>对应接口设计报告 5.29：返回分组总数与分组统计信息。</p>
 */
public record DeviceGroupListVO(long total, List<Item> records) {

  /**
   * 分组记录。
   *
   * @param id              分组编号（如 GRP-01）
   * @param name            分组名称
   * @param deviceCount     设备数量
   * @param strategyEnabled 是否启用联动策略
   * @param updatedAt       更新时间
   */
  public record Item(
      String id,
      String name,
      long deviceCount,
      boolean strategyEnabled,
      String updatedAt
  ) {
  }
}
