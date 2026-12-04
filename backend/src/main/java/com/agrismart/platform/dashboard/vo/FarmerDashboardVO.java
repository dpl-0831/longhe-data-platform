package com.agrismart.platform.dashboard.vo;

import java.util.List;

/**
 * 农户首页响应数据。
 *
 * <p>对应接口设计报告 5.8 农户首页：按当前登录用户统计地块、任务与告警。</p>
 *
 * @param plotCount        地块数量
 * @param pendingTaskCount 待执行任务数
 * @param monthDoneCount   本月已完成任务数
 * @param alertCount       未归档告警数
 * @param parcels          我的地块
 * @param todayTasks       今日任务
 */
public record FarmerDashboardVO(
    long plotCount,
    long pendingTaskCount,
    long monthDoneCount,
    long alertCount,
    List<ParcelItem> parcels,
    List<TodayTaskItem> todayTasks) {

  /**
   * 地块项。
   *
   * @param name   地块名称
   * @param crop   当前作物
   * @param status 状态文案
   */
  public record ParcelItem(String name, String crop, String status) {
  }

  /**
   * 今日任务项。
   *
   * @param code   工单编号
   * @param name   工单名称
   * @param parcel 地块名称
   * @param time   打卡时间 HH:mm，未打卡为空串
   * @param status 状态编码
   */
  public record TodayTaskItem(String code, String name, String parcel, String time, String status) {
  }
}
