package com.agrismart.platform.analysis.service;

import com.agrismart.platform.analysis.repository.AnalysisRepository;
import com.agrismart.platform.analysis.repository.AnalysisRepository.Averages;
import com.agrismart.platform.analysis.repository.AnalysisRepository.BucketRow;
import com.agrismart.platform.analysis.vo.EnvironmentAnalysisVO;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 环境趋势分析业务服务。
 *
 * <p>负责参数组合校验、时间轴补齐与统计计算：days 与 startDate/endDate 二选一，
 * 查询跨度不超过 30 天；工作台近 24 小时趋势复用 hour 粒度。</p>
 */
@Service
public class AnalysisService {

  private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

  private static final DateTimeFormatter HOUR_KEY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH");
  private static final DateTimeFormatter HOUR_LABEL = DateTimeFormatter.ofPattern("HH:00");
  private static final DateTimeFormatter DAY_KEY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("MM-dd");

  private final AnalysisRepository analysisRepository;

  public AnalysisService(AnalysisRepository analysisRepository) {
    this.analysisRepository = analysisRepository;
  }

  /**
   * 环境趋势分析。
   *
   * @param plot        地块名称，可为空
   * @param startDate   开始日期（与 days 二选一）
   * @param endDate     结束日期（与 days 二选一）
   * @param days        最近天数（与日期二选一）
   * @param granularity 粒度 hour / day，默认 hour
   * @return 环境趋势分析数据
   */
  public EnvironmentAnalysisVO analyze(String plot, LocalDate startDate, LocalDate endDate,
      Integer days, String granularity) {
    String resolvedGranularity = resolveGranularity(granularity);
    LocalDate[] range = resolveRange(startDate, endDate, days);
    LocalDate start = range[0];
    LocalDate end = range[1];

    LocalDateTime startTime = start.atStartOfDay();
    LocalDateTime endTime = end.plusDays(1).atStartOfDay();
    boolean hourly = "hour".equals(resolvedGranularity);

    List<BucketRow> rows = analysisRepository.findBuckets(
        plot, startTime, endTime, resolvedGranularity);
    Map<String, BucketRow> bucketIndex = new LinkedHashMap<>();
    for (BucketRow row : rows) {
      bucketIndex.put(row.key(), row);
    }

    List<String> timeAxis = new ArrayList<>();
    List<Double> temperature = new ArrayList<>();
    List<Double> humidity = new ArrayList<>();
    List<Integer> light = new ArrayList<>();
    List<Integer> co2 = new ArrayList<>();

    Double maxTemperature = null;
    String maxTemperatureTime = "";
    Double minHumidity = null;
    String minHumidityTime = "";

    LocalDateTime cursor = startTime;
    while (cursor.isBefore(endTime)) {
      String key = hourly ? cursor.format(HOUR_KEY) : cursor.format(DAY_KEY);
      String label = hourly ? cursor.format(HOUR_LABEL) : cursor.format(DAY_LABEL);
      timeAxis.add(label);

      BucketRow bucket = bucketIndex.get(key);
      Double temp = bucket == null ? null : round1(bucket.temperature());
      Double humid = bucket == null ? null : round1(bucket.humidity());
      temperature.add(temp);
      humidity.add(humid);
      light.add(bucket == null ? null : roundInt(bucket.light()));
      co2.add(bucket == null ? null : roundInt(bucket.co2()));

      if (temp != null && (maxTemperature == null || temp > maxTemperature)) {
        maxTemperature = temp;
        maxTemperatureTime = label;
      }
      if (humid != null && (minHumidity == null || humid < minHumidity)) {
        minHumidity = humid;
        minHumidityTime = label;
      }

      cursor = hourly ? cursor.plusHours(1) : cursor.plusDays(1);
    }

    Averages averages = analysisRepository.findAverages(plot, startTime, endTime);
    long totalDays = ChronoUnit.DAYS.between(start, end) + 1;
    LocalDateTime previousEnd = startTime;
    LocalDateTime previousStart = startTime.minusDays(totalDays);
    Averages previous = analysisRepository.findAverages(plot, previousStart, previousEnd);

    EnvironmentAnalysisVO.Stats stats = new EnvironmentAnalysisVO.Stats(
        new EnvironmentAnalysisVO.StatPoint(maxTemperature, maxTemperatureTime),
        new EnvironmentAnalysisVO.StatPoint(minHumidity, minHumidityTime),
        round1(averages.avgTemperature()),
        round1(averages.avgHumidity()),
        roundInt(averages.avgLight()),
        roundInt(averages.avgCo2())
    );

    EnvironmentAnalysisVO result = new EnvironmentAnalysisVO(
        StringUtils.hasText(plot) ? plot.trim() : "",
        timeAxis,
        temperature,
        humidity,
        light,
        co2,
        stats,
        round1(previous.avgTemperature()),
        round1(previous.avgHumidity())
    );
    log.info("环境趋势分析完成 plot={} start={} end={} granularity={} points={}",
        result.plot(), start, end, resolvedGranularity, timeAxis.size());
    return result;
  }

  private String resolveGranularity(String granularity) {
    if (!StringUtils.hasText(granularity)) {
      return "hour";
    }
    String value = granularity.trim().toLowerCase(Locale.ROOT);
    if (!"hour".equals(value) && !"day".equals(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "granularity 仅支持 hour 或 day");
    }
    return value;
  }

  private LocalDate[] resolveRange(LocalDate startDate, LocalDate endDate, Integer days) {
    if (days != null && (startDate != null || endDate != null)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "days 与 startDate/endDate 不能同时使用");
    }
    LocalDate start;
    LocalDate end;
    if (days != null) {
      if (days < 1 || days > 30) {
        throw new BusinessException(ErrorCode.VALIDATION_FAILED, "days 取值范围为 1-30");
      }
      end = LocalDate.now();
      start = end.minusDays(days - 1L);
    } else {
      if (startDate == null || endDate == null) {
        throw new BusinessException(ErrorCode.VALIDATION_FAILED, "startDate 与 endDate 不能为空");
      }
      start = startDate;
      end = endDate;
    }
    if (start.isAfter(end)) {
      throw new BusinessException(ErrorCode.EXPORT_PARAM_INVALID, "开始日期不能晚于结束日期");
    }
    if (ChronoUnit.DAYS.between(start, end) > 30) {
      throw new BusinessException(ErrorCode.EXPORT_PARAM_INVALID, "查询跨度不能超过30天");
    }
    return new LocalDate[] {start, end};
  }

  private Double round1(Double value) {
    if (value == null) {
      return null;
    }
    return Math.round(value * 10.0) / 10.0;
  }

  private Integer roundInt(Double value) {
    if (value == null) {
      return null;
    }
    return (int) Math.round(value);
  }
}
