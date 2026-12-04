package com.agrismart.platform.analysis.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 环境趋势分析数据访问层。
 *
 * <p>按小时或按天对 iot_sensor_data 做均值聚合，支持按地块名称过滤；
 * 同时提供区间整体均值查询，用于统计指标与上一周期对比。</p>
 */
@Repository
public class AnalysisRepository {

  private static final String BASE_QUERY = """
      FROM iot_sensor_data sd
      JOIN iot_device d ON d.id = sd.device_id
      LEFT JOIN farm_parcel p ON p.id = d.parcel_id
     WHERE sd.reported_at >= ? AND sd.reported_at < ?
      """;

  private final JdbcTemplate jdbcTemplate;

  public AnalysisRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 按粒度聚合环境数据。
   *
   * @param plot        地块名称，可为空
   * @param start       开始时间（含）
   * @param end         结束时间（不含）
   * @param granularity 粒度：hour / day
   * @return 分桶聚合行
   */
  public List<BucketRow> findBuckets(String plot, LocalDateTime start, LocalDateTime end,
      String granularity) {
    String bucketExpression = "day".equals(granularity)
        ? "DATE_FORMAT(sd.reported_at, '%Y-%m-%d')"
        : "DATE_FORMAT(sd.reported_at, '%Y-%m-%d %H')";

    StringBuilder sql = new StringBuilder("SELECT " + bucketExpression + " AS bucket_key,")
        .append(" AVG(sd.temperature) AS avg_temp,")
        .append(" AVG(sd.humidity) AS avg_humidity,")
        .append(" AVG(sd.light) AS avg_light,")
        .append(" AVG(sd.co2) AS avg_co2 ")
        .append(BASE_QUERY);
    List<Object> args = new ArrayList<>();
    args.add(Timestamp.valueOf(start));
    args.add(Timestamp.valueOf(end));
    appendPlotCondition(sql, args, plot);
    sql.append(" GROUP BY bucket_key ORDER BY bucket_key");

    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) ->
        new BucketRow(
            resultSet.getString("bucket_key"),
            resultSet.getObject("avg_temp", Double.class),
            resultSet.getObject("avg_humidity", Double.class),
            resultSet.getObject("avg_light", Double.class),
            resultSet.getObject("avg_co2", Double.class)
        ), args.toArray());
  }

  /**
   * 查询区间的整体均值。
   *
   * @param plot  地块名称，可为空
   * @param start 开始时间（含）
   * @param end   结束时间（不含）
   * @return 整体均值
   */
  public Averages findAverages(String plot, LocalDateTime start, LocalDateTime end) {
    StringBuilder sql = new StringBuilder("""
        SELECT AVG(sd.temperature) AS avg_temp,
               AVG(sd.humidity) AS avg_humidity,
               AVG(sd.light) AS avg_light,
               AVG(sd.co2) AS avg_co2
        """).append(BASE_QUERY);
    List<Object> args = new ArrayList<>();
    args.add(Timestamp.valueOf(start));
    args.add(Timestamp.valueOf(end));
    appendPlotCondition(sql, args, plot);

    return jdbcTemplate.queryForObject(sql.toString(), (resultSet, rowNum) ->
        new Averages(
            resultSet.getObject("avg_temp", Double.class),
            resultSet.getObject("avg_humidity", Double.class),
            resultSet.getObject("avg_light", Double.class),
            resultSet.getObject("avg_co2", Double.class)
        ), args.toArray());
  }

  private void appendPlotCondition(StringBuilder sql, List<Object> args, String plot) {
    if (StringUtils.hasText(plot)) {
      sql.append(" AND p.name = ?");
      args.add(plot.trim());
    }
  }

  /**
   * 分桶聚合行。
   *
   * @param key         分桶键（小时为 yyyy-MM-dd HH，天为 yyyy-MM-dd）
   * @param temperature 平均温度
   * @param humidity    平均湿度
   * @param light       平均光照
   * @param co2         平均 CO₂
   */
  public record BucketRow(String key, Double temperature, Double humidity, Double light,
      Double co2) {
  }

  /**
   * 区间整体均值。
   *
   * @param avgTemperature 平均温度
   * @param avgHumidity    平均湿度
   * @param avgLight       平均光照
   * @param avgCo2         平均 CO₂
   */
  public record Averages(Double avgTemperature, Double avgHumidity, Double avgLight,
      Double avgCo2) {
  }
}
