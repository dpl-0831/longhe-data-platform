package com.agrismart.platform.dashboard.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 工作台数据访问层。
 *
 * <p>按接口设计报告 5.4、5.7、5.8 的口径聚合园区、地块、设备、传感器与告警数据。
 * parkId 为空时按全园区统计；所有统计均直接下推到 MySQL，避免应用层搬运明细。</p>
 */
@Repository
public class DashboardRepository {

  private final JdbcTemplate jdbcTemplate;

  public DashboardRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 今日与昨日的环境均值。
   *
   * @param parkId 园区 id，可为空
   * @return 今日温度、湿度、土壤湿度与昨日温度、湿度均值
   */
  public AverageMetrics findAverageMetrics(Long parkId) {
    StringBuilder sql = new StringBuilder("""
        SELECT AVG(CASE WHEN sd.reported_at >= CURDATE()
                         AND sd.reported_at < CURDATE() + INTERVAL 1 DAY
                        THEN sd.temperature END) AS today_temp,
               AVG(CASE WHEN sd.reported_at >= CURDATE()
                         AND sd.reported_at < CURDATE() + INTERVAL 1 DAY
                        THEN sd.humidity END) AS today_humidity,
               AVG(CASE WHEN sd.reported_at >= CURDATE()
                         AND sd.reported_at < CURDATE() + INTERVAL 1 DAY
                        THEN sd.soil_moisture END) AS today_soil,
               AVG(CASE WHEN sd.reported_at >= CURDATE() - INTERVAL 1 DAY
                         AND sd.reported_at < CURDATE()
                        THEN sd.temperature END) AS prev_temp,
               AVG(CASE WHEN sd.reported_at >= CURDATE() - INTERVAL 1 DAY
                         AND sd.reported_at < CURDATE()
                        THEN sd.humidity END) AS prev_humidity
          FROM iot_sensor_data sd
          JOIN iot_device d ON d.id = sd.device_id
         WHERE sd.reported_at >= CURDATE() - INTERVAL 1 DAY
           AND sd.reported_at < CURDATE() + INTERVAL 1 DAY
        """);
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND d.park_id = ?");
      args.add(parkId);
    }
    return jdbcTemplate.queryForObject(sql.toString(), (resultSet, rowNum) ->
        new AverageMetrics(
            resultSet.getObject("today_temp", Double.class),
            resultSet.getObject("today_humidity", Double.class),
            resultSet.getObject("today_soil", Double.class),
            resultSet.getObject("prev_temp", Double.class),
            resultSet.getObject("prev_humidity", Double.class)
        ), args.toArray());
  }

  /**
   * 按状态统计设备数量。
   *
   * @param parkId 园区 id，可为空
   * @return 状态 → 数量
   */
  public Map<String, Long> countDevicesByStatus(Long parkId) {
    StringBuilder sql = new StringBuilder(
        "SELECT status, COUNT(*) AS cnt FROM iot_device WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND park_id = ?");
      args.add(parkId);
    }
    sql.append(" GROUP BY status");

    Map<String, Long> result = new HashMap<>();
    jdbcTemplate.query(sql.toString(), resultSet -> {
      result.put(resultSet.getString("status"), resultSet.getLong("cnt"));
    }, args.toArray());
    return result;
  }

  /**
   * 统计设备总数。
   *
   * @param parkId 园区 id，可为空
   * @return 设备总数
   */
  public long countDevices(Long parkId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM iot_device WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND park_id = ?");
      args.add(parkId);
    }
    return queryCount(sql.toString(), args);
  }

  /**
   * 统计今日告警数量（按告警关联设备或地块所属园区过滤）。
   *
   * @param parkId 园区 id，可为空
   * @return 今日告警数
   */
  public long countTodayAlerts(Long parkId) {
    StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
          FROM alert_record a
          LEFT JOIN iot_device d ON d.id = a.device_id
          LEFT JOIN farm_parcel p ON p.id = a.parcel_id
         WHERE a.occurred_at >= CURDATE()
           AND a.occurred_at < CURDATE() + INTERVAL 1 DAY
        """);
    List<Object> args = new ArrayList<>();
    appendAlertParkCondition(sql, args, parkId);
    return queryCount(sql.toString(), args);
  }

  /**
   * 近 24 小时按小时聚合的环境趋势。
   *
   * @param parkId 园区 id，可为空
   * @return 小时趋势行
   */
  public List<TrendRow> findHourlyTrend(Long parkId) {
    StringBuilder sql = new StringBuilder("""
        SELECT DATE_FORMAT(sd.reported_at, '%H:00') AS hour_label,
               AVG(sd.temperature) AS avg_temp,
               AVG(sd.humidity) AS avg_humidity
          FROM iot_sensor_data sd
          JOIN iot_device d ON d.id = sd.device_id
         WHERE sd.reported_at >= DATE_SUB(NOW(), INTERVAL 24 HOUR)
        """);
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND d.park_id = ?");
      args.add(parkId);
    }
    sql.append(" GROUP BY hour_label ORDER BY MIN(sd.reported_at)");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) ->
        new TrendRow(
            resultSet.getString("hour_label"),
            resultSet.getObject("avg_temp", Double.class),
            resultSet.getObject("avg_humidity", Double.class)
        ), args.toArray());
  }

  /**
   * 查询最新告警（工作台总览）。
   *
   * @param parkId 园区 id，可为空
   * @param limit  返回条数
   * @return 告警行
   */
  public List<AlertRow> findLatestAlerts(Long parkId, int limit) {
    StringBuilder sql = new StringBuilder("""
        SELECT a.id, a.title, a.content,
               DATE_FORMAT(a.occurred_at, '%H:%i') AS alert_time,
               a.level, a.status
          FROM alert_record a
          LEFT JOIN iot_device d ON d.id = a.device_id
          LEFT JOIN farm_parcel p ON p.id = a.parcel_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendAlertParkCondition(sql, args, parkId);
    sql.append(" ORDER BY a.occurred_at DESC LIMIT ?");
    args.add(limit);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) ->
        new AlertRow(
            resultSet.getLong("id"),
            resultSet.getString("title"),
            resultSet.getString("content"),
            resultSet.getString("alert_time"),
            resultSet.getString("level"),
            resultSet.getString("status")
        ), args.toArray());
  }

  /**
   * 统计指定状态的告警数量。
   *
   * @param parkId 园区 id，可为空
   * @param status 告警状态
   * @return 数量
   */
  public long countAlertsByStatus(Long parkId, String status) {
    StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
          FROM alert_record a
          LEFT JOIN iot_device d ON d.id = a.device_id
          LEFT JOIN farm_parcel p ON p.id = a.parcel_id
         WHERE a.status = ?
        """);
    List<Object> args = new ArrayList<>();
    args.add(status);
    appendAlertParkCondition(sql, args, parkId);
    return queryCount(sql.toString(), args);
  }

  /**
   * 统计地块数量。
   *
   * @param parkId 园区 id，可为空
   * @return 地块数
   */
  public long countParcels(Long parkId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_parcel WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND park_id = ?");
      args.add(parkId);
    }
    return queryCount(sql.toString(), args);
  }

  /**
   * 统计本周工单数量。
   *
   * @param parkId 园区 id，可为空
   * @return 本周工单数
   */
  public long countWeekTasks(Long parkId) {
    StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*) FROM farm_task
         WHERE YEARWEEK(plan_date, 1) = YEARWEEK(CURDATE(), 1)
        """);
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND park_id = ?");
      args.add(parkId);
    }
    return queryCount(sql.toString(), args);
  }

  /**
   * 查询最新告警（主管首页，含告警对象）。
   *
   * @param parkId 园区 id，可为空
   * @param limit  返回条数
   * @return 告警行
   */
  public List<ManagerAlertRow> findManagerAlerts(Long parkId, int limit) {
    StringBuilder sql = new StringBuilder("""
        SELECT a.id,
               DATE_FORMAT(a.occurred_at, '%m-%d %H:%i') AS alert_time,
               COALESCE(p.name, d.name, '未知对象') AS target,
               a.content, a.level
          FROM alert_record a
          LEFT JOIN farm_parcel p ON p.id = a.parcel_id
          LEFT JOIN iot_device d ON d.id = a.device_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendAlertParkCondition(sql, args, parkId);
    sql.append(" ORDER BY a.occurred_at DESC LIMIT ?");
    args.add(limit);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) ->
        new ManagerAlertRow(
            resultSet.getLong("id"),
            resultSet.getString("alert_time"),
            resultSet.getString("target"),
            resultSet.getString("content"),
            resultSet.getString("level")
        ), args.toArray());
  }

  /**
   * 查询本周工单进度原始数据。
   *
   * @param parkId 园区 id，可为空
   * @param limit  返回条数
   * @return 工单名称与状态
   */
  public List<TaskProgressRow> findWeekTaskProgress(Long parkId, int limit) {
    StringBuilder sql = new StringBuilder("""
        SELECT name, status FROM farm_task
         WHERE YEARWEEK(plan_date, 1) = YEARWEEK(CURDATE(), 1)
        """);
    List<Object> args = new ArrayList<>();
    if (parkId != null) {
      sql.append(" AND park_id = ?");
      args.add(parkId);
    }
    sql.append(" ORDER BY plan_date, id LIMIT ?");
    args.add(limit);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) ->
        new TaskProgressRow(
            resultSet.getString("name"),
            resultSet.getString("status")
        ), args.toArray());
  }

  /**
   * 统计当前用户名下地块数量。
   *
   * @param userId 用户 id
   * @return 地块数
   */
  public long countParcelsByOwner(long userId) {
    return queryCount("SELECT COUNT(*) FROM farm_parcel WHERE owner_id = ?",
        new ArrayList<>(List.of(userId)));
  }

  /**
   * 统计当前用户指定状态的工单数量。
   *
   * @param userId 用户 id
   * @param status 工单状态
   * @return 数量
   */
  public long countTasksByWorkerAndStatus(long userId, String status) {
    return queryCount("SELECT COUNT(*) FROM farm_task WHERE worker_id = ? AND status = ?",
        new ArrayList<>(List.of(userId, status)));
  }

  /**
   * 统计当前用户本月已完成工单数量。
   *
   * @param userId 用户 id
   * @return 数量
   */
  public long countDoneTasksThisMonth(long userId) {
    return queryCount("""
        SELECT COUNT(*) FROM farm_task
         WHERE worker_id = ? AND status = 'done'
           AND YEAR(actual_date) = YEAR(CURDATE())
           AND MONTH(actual_date) = MONTH(CURDATE())
        """, new ArrayList<>(List.of(userId)));
  }

  /**
   * 统计当前用户地块的未归档告警数量。
   *
   * @param userId 用户 id
   * @return 数量
   */
  public long countAlertsForOwner(long userId) {
    return queryCount("""
        SELECT COUNT(*)
          FROM alert_record a
          JOIN farm_parcel p ON p.id = a.parcel_id
         WHERE p.owner_id = ? AND a.status <> 'archived'
        """, new ArrayList<>(List.of(userId)));
  }

  /**
   * 查询当前用户名下地块。
   *
   * @param userId 用户 id
   * @return 地块行
   */
  public List<ParcelRow> findParcelsByOwner(long userId) {
    return jdbcTemplate.query("""
        SELECT name, crop, status FROM farm_parcel
         WHERE owner_id = ? ORDER BY id
        """, (resultSet, rowNum) ->
        new ParcelRow(
            resultSet.getString("name"),
            resultSet.getString("crop"),
            resultSet.getString("status")
        ), userId);
  }

  /**
   * 查询当前用户今日工单。
   *
   * @param userId 用户 id
   * @return 今日工单行
   */
  public List<TodayTaskRow> findTodayTasks(long userId) {
    return jdbcTemplate.query("""
        SELECT t.code, t.name,
               COALESCE(p.name, '') AS parcel_name,
               COALESCE(DATE_FORMAT(t.clockin_time, '%H:%i'), '') AS task_time,
               t.status
          FROM farm_task t
          LEFT JOIN farm_parcel p ON p.id = t.parcel_id
         WHERE t.worker_id = ? AND t.plan_date = CURDATE()
         ORDER BY FIELD(t.status, 'in_progress', 'pending', 'done'), t.id
        """, (resultSet, rowNum) ->
        new TodayTaskRow(
            resultSet.getString("code"),
            resultSet.getString("name"),
            resultSet.getString("parcel_name"),
            resultSet.getString("task_time"),
            resultSet.getString("status")
        ), userId);
  }

  private void appendAlertParkCondition(StringBuilder sql, List<Object> args, Long parkId) {
    if (parkId != null) {
      sql.append(" AND (d.park_id = ? OR p.park_id = ?)");
      args.add(parkId);
      args.add(parkId);
    }
  }

  private long queryCount(String sql, List<Object> args) {
    Long count = jdbcTemplate.queryForObject(sql, Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 今日/昨日环境均值。
   *
   * @param todayAvgTemp       今日平均温度
   * @param todayAvgHumidity   今日平均湿度
   * @param todaySoilMoisture  今日平均土壤湿度
   * @param previousAvgTemp    昨日平均温度
   * @param previousAvgHumidity 昨日平均湿度
   */
  public record AverageMetrics(
      Double todayAvgTemp,
      Double todayAvgHumidity,
      Double todaySoilMoisture,
      Double previousAvgTemp,
      Double previousAvgHumidity) {
  }

  /**
   * 小时趋势行。
   *
   * @param hour        小时刻度
   * @param temperature 平均温度
   * @param humidity    平均湿度
   */
  public record TrendRow(String hour, Double temperature, Double humidity) {
  }

  /**
   * 总览告警行。
   *
   * @param id      告警 id
   * @param title   标题
   * @param content 描述
   * @param time    时间 HH:mm
   * @param level   级别
   * @param status  状态
   */
  public record AlertRow(long id, String title, String content, String time, String level,
      String status) {
  }

  /**
   * 主管首页告警行。
   *
   * @param id      告警 id
   * @param time    时间 MM-dd HH:mm
   * @param target  告警对象
   * @param content 描述
   * @param level   级别
   */
  public record ManagerAlertRow(long id, String time, String target, String content, String level) {
  }

  /**
   * 工单进度行。
   *
   * @param name   工单名称
   * @param status 工单状态
   */
  public record TaskProgressRow(String name, String status) {
  }

  /**
   * 地块行。
   *
   * @param name   地块名称
   * @param crop   当前作物
   * @param status 状态编码
   */
  public record ParcelRow(String name, String crop, String status) {
  }

  /**
   * 今日工单行。
   *
   * @param code   工单编号
   * @param name   工单名称
   * @param parcel 地块名称
   * @param time   打卡时间
   * @param status 状态编码
   */
  public record TodayTaskRow(String code, String name, String parcel, String time, String status) {
  }
}
