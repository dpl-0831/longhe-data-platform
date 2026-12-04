package com.agrismart.platform.iot.vo;

import java.util.List;

/**
 * 设备列表响应。
 *
 * <p>对应接口设计报告 5.9：包含分页信息、设备状态统计与设备记录。</p>
 */
public record DeviceListVO(
    long total,
    int page,
    int size,
    Stats stats,
    List<Item> records
) {

  /**
   * 设备状态统计。
   *
   * @param online  在线数
   * @param offline 离线数
   * @param fault   故障数
   */
  public record Stats(long online, long offline, long fault) {
  }

  /**
   * 设备记录。
   *
   * @param id         设备编号（如 DEV-1001）
   * @param name       设备名称
   * @param mac        MAC 地址
   * @param type       设备类型
   * @param greenhouse 所属大棚
   * @param status     状态 online/offline/fault
   * @param accessTime 接入时间
   * @param latest     最新遥测
   */
  public record Item(
      String id,
      String name,
      String mac,
      String type,
      String greenhouse,
      String status,
      String accessTime,
      Latest latest
  ) {
  }

  /**
   * 最新遥测值。
   *
   * @param temperature 空气温度
   * @param humidity    空气湿度
   * @param time        上报时刻 HH:mm:ss
   */
  public record Latest(Double temperature, Double humidity, String time) {
  }
}
