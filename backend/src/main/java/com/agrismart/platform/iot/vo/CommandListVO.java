package com.agrismart.platform.iot.vo;

import java.util.List;

/**
 * 控制指令记录列表响应。
 *
 * <p>对应接口设计报告 5.30：支持设备、执行结果、关键字与日期范围筛选。</p>
 */
public record CommandListVO(long total, int page, int size, List<Item> records) {

  /**
   * 控制指令记录。
   *
   * @param id         指令主键
   * @param deviceId   设备编号
   * @param deviceName 设备名称
   * @param action     指令动作
   * @param operator   操作人
   * @param source     来源（web/app/strategy）
   * @param result     执行结果（成功/失败/超时）
   * @param createdAt  下发时间
   * @param remark     备注
   */
  public record Item(
      long id,
      String deviceId,
      String deviceName,
      String action,
      String operator,
      String source,
      String result,
      String createdAt,
      String remark
  ) {
  }
}
