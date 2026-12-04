package com.agrismart.platform.analysis.vo;

import java.util.List;

/**
 * 环境趋势分析响应数据。
 *
 * <p>对应接口设计报告 5.21 环境趋势分析：时间轴、温度/湿度/光照/CO₂ 序列、
 * 极值与均值统计，以及与上一等长周期的均值对比。</p>
 *
 * @param plot               地块名称
 * @param timeAxis           时间轴刻度
 * @param temperature        温度序列
 * @param humidity           湿度序列
 * @param light              光照序列
 * @param co2                CO₂ 序列
 * @param stats              统计指标
 * @param prevAvgTemperature 上一周期平均温度
 * @param prevAvgHumidity    上一周期平均湿度
 */
public record EnvironmentAnalysisVO(
    String plot,
    List<String> timeAxis,
    List<Double> temperature,
    List<Double> humidity,
    List<Integer> light,
    List<Integer> co2,
    Stats stats,
    Double prevAvgTemperature,
    Double prevAvgHumidity) {

  /**
   * 统计指标。
   *
   * @param maxTemperature 最高温度及时间
   * @param minHumidity    最低湿度及时间
   * @param avgTemperature 平均温度
   * @param avgHumidity    平均湿度
   * @param avgLight       平均光照
   * @param avgCo2         平均 CO₂
   */
  public record Stats(
      StatPoint maxTemperature,
      StatPoint minHumidity,
      Double avgTemperature,
      Double avgHumidity,
      Integer avgLight,
      Integer avgCo2) {
  }

  /**
   * 极值点。
   *
   * @param value 数值
   * @param time  对应时间刻度
   */
  public record StatPoint(Double value, String time) {
  }
}
