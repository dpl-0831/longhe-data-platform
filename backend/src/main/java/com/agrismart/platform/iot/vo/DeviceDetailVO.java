package com.agrismart.platform.iot.vo;

import java.util.List;

/**
 * 设备详情与遥测响应。
 *
 * <p>对应接口设计报告 5.28：recent 返回近 2 小时、每 10 分钟一条，最多 12 条。</p>
 */
public record DeviceDetailVO(
    String id,
    String name,
    String mac,
    String type,
    String greenhouse,
    String status,
    String accessTime,
    DeviceListVO.Latest latest,
    List<Point> recent
) {

  /**
   * 遥测点。
   *
   * @param time        时刻 HH:mm
   * @param temperature 空气温度
   * @param humidity    空气湿度
   */
  public record Point(String time, Double temperature, Double humidity) {
  }
}
