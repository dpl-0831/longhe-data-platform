package com.agrismart.platform.iot.vo;

import java.util.List;

/**
 * 维修工单列表响应。
 *
 * <p>对应接口设计报告 5.24：支持状态、关键字与紧急程度筛选。</p>
 */
public record RepairListVO(long total, int page, int size, List<Item> records) {

  /**
   * 维修工单记录。
   *
   * @param id         工单主键
   * @param code       工单号
   * @param deviceId   设备编号
   * @param deviceName 设备名称
   * @param faultDesc  故障描述
   * @param priority   紧急程度（一般/紧急）
   * @param status     状态编码
   * @param reporter   报修人
   * @param reportTime 报修时间
   * @param assignee   维修人，未派单为 null
   */
  public record Item(
      long id,
      String code,
      String deviceId,
      String deviceName,
      String faultDesc,
      String priority,
      String status,
      String reporter,
      String reportTime,
      String assignee
  ) {
  }
}
