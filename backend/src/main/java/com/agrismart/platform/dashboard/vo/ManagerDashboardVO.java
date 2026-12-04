package com.agrismart.platform.dashboard.vo;

import java.util.List;

/**
 * 园区主管首页响应数据。
 *
 * <p>对应接口设计报告 5.7 主管首页：设备在线统计、待处理告警、
 * 地块数量、本周工单与工单进度。</p>
 *
 * @param deviceOnline  在线设备数
 * @param deviceTotal   设备总数
 * @param alertPending  待处理告警数
 * @param parcelCount   地块数量
 * @param weekTaskTotal 本周工单总数
 * @param alerts        最新告警
 * @param taskProgress  本周工单进度
 */
public record ManagerDashboardVO(
    long deviceOnline,
    long deviceTotal,
    long alertPending,
    long parcelCount,
    long weekTaskTotal,
    List<AlertItem> alerts,
    List<TaskProgressItem> taskProgress) {

  /**
   * 告警项。
   *
   * @param id      告警 id
   * @param time    发生时间 MM-dd HH:mm
   * @param target  告警对象（地块或设备）
   * @param content 描述
   * @param level   级别文案
   */
  public record AlertItem(long id, String time, String target, String content, String level) {
  }

  /**
   * 工单进度项。
   *
   * @param name 工单名称
   * @param pct  完成百分比
   */
  public record TaskProgressItem(String name, int pct) {
  }
}
