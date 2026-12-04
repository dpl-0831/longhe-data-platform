package com.agrismart.platform.dashboard.vo;

import java.util.List;

/**
 * 工作台总览响应数据。
 *
 * <p>对应接口设计报告 5.4 工作台总览：KPI 指标、设备状态分布、
 * 近 24 小时环境趋势与最新告警。</p>
 *
 * @param kpi              KPI 指标
 * @param deviceStatus     设备状态分布
 * @param environmentTrend 近 24 小时环境趋势
 * @param latestAlerts     最新告警
 */
public record OverviewVO(
    Kpi kpi,
    List<DeviceStatusItem> deviceStatus,
    EnvironmentTrend environmentTrend,
    List<AlertItem> latestAlerts) {

  /**
   * KPI 指标。
   *
   * @param todayAvgTemp    今日平均温度（℃）
   * @param tempTrend       温度较昨日变化（℃）
   * @param soilHumidity    今日平均土壤湿度（%）
   * @param humidityTrend   湿度较昨日变化（%）
   * @param deviceTotal     设备总数
   * @param todayAlertCount 今日告警数
   */
  public record Kpi(
      double todayAvgTemp,
      double tempTrend,
      double soilHumidity,
      double humidityTrend,
      long deviceTotal,
      long todayAlertCount) {
  }

  /**
   * 设备状态分布项。
   *
   * @param status 状态文案（在线/离线/告警）
   * @param value  数量
   */
  public record DeviceStatusItem(String status, long value) {
  }

  /**
   * 近 24 小时环境趋势（按小时聚合）。
   *
   * @param hours       小时刻度，如 09:00
   * @param temperature 温度序列
   * @param humidity    湿度序列
   */
  public record EnvironmentTrend(List<String> hours, List<Double> temperature,
      List<Double> humidity) {
  }

  /**
   * 最新告警项。
   *
   * @param id      告警 id
   * @param title   标题
   * @param content 描述
   * @param time    发生时间 HH:mm
   * @param level   级别文案
   * @param status  状态文案
   */
  public record AlertItem(long id, String title, String content, String time, String level,
      String status) {
  }
}
