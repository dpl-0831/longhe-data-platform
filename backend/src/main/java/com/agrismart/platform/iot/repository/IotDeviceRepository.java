package com.agrismart.platform.iot.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 设备数据访问层。
 *
 * <p>对应接口设计报告 5.9、5.10、5.27、5.28：设备分页查询、状态统计、
 * 详情读取、MAC 唯一性校验与设备增删改。所属大棚通过 farm_parcel 关联，
 * 对外字段 greenhouse 即地块名称。</p>
 */
@Repository
public class IotDeviceRepository {

  private static final String SELECT_COLUMNS = """
      SELECT d.id,
             d.code,
             d.name,
             d.mac,
             d.type,
             d.parcel_id,
             p.name AS greenhouse,
             d.park_id,
             d.status,
             d.access_time,
             d.latest_report_at
        FROM iot_device d
        LEFT JOIN farm_parcel p ON p.id = d.parcel_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public IotDeviceRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计设备数量。
   *
   * @param status  状态，可为空
   * @param keyword 名称或 MAC 关键字，可为空
   * @return 总数
   */
  public long countDevices(String status, String keyword) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM iot_device d WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0 : count;
  }

  /**
   * 分页查询设备。
   *
   * @param status  状态，可为空
   * @param keyword 名称或 MAC 关键字，可为空
   * @param offset  偏移量
   * @param size    每页条数
   * @return 设备行
   */
  public List<DeviceRow> findDevices(String status, String keyword, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword);
    sql.append(" ORDER BY d.id LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new DeviceRow(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        resultSet.getString("name"),
        resultSet.getString("mac"),
        resultSet.getString("type"),
        resultSet.getObject("parcel_id", Long.class),
        resultSet.getString("greenhouse"),
        resultSet.getObject("park_id", Long.class),
        resultSet.getString("status"),
        toLocalDateTime(resultSet.getTimestamp("access_time")),
        toLocalDateTime(resultSet.getTimestamp("latest_report_at"))
    ), args.toArray());
  }

  /**
   * 按状态统计设备数量。
   *
   * @return 状态 → 数量
   */
  public Map<String, Long> countByStatus() {
    Map<String, Long> result = new HashMap<>();
    jdbcTemplate.query("SELECT status, COUNT(*) AS cnt FROM iot_device GROUP BY status",
        (org.springframework.jdbc.core.RowCallbackHandler) resultSet ->
            result.put(resultSet.getString("status"), resultSet.getLong("cnt")));
    return result;
  }

  /**
   * 按设备编号查询。
   *
   * @param code 设备编号
   * @return 设备行
   */
  public Optional<DeviceRow> findByCode(String code) {
    List<DeviceRow> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE d.code = ?",
        (resultSet, rowNum) -> new DeviceRow(
            resultSet.getLong("id"),
            resultSet.getString("code"),
            resultSet.getString("name"),
            resultSet.getString("mac"),
            resultSet.getString("type"),
            resultSet.getObject("parcel_id", Long.class),
            resultSet.getString("greenhouse"),
            resultSet.getObject("park_id", Long.class),
            resultSet.getString("status"),
            toLocalDateTime(resultSet.getTimestamp("access_time")),
            toLocalDateTime(resultSet.getTimestamp("latest_report_at"))
        ), code);
    return rows.stream().findFirst();
  }

  /**
   * 按大棚名称查询地块（忽略空格差异）。
   *
   * @param name 大棚名称
   * @return 地块信息
   */
  public Optional<ParcelRow> findParcelByName(String name) {
    String sql = """
        SELECT id, name, park_id
          FROM farm_parcel
         WHERE name = ? OR REPLACE(name, ' ', '') = REPLACE(?, ' ', '')
         LIMIT 1
        """;
    List<ParcelRow> rows = jdbcTemplate.query(sql, (resultSet, rowNum) -> new ParcelRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getObject("park_id", Long.class)
    ), name, name);
    return rows.stream().findFirst();
  }

  /**
   * 判断 MAC 是否已被其他设备占用。
   *
   * @param mac          MAC 地址（统一大写）
   * @param excludeCode  排除的设备编号，可为空
   * @return 是否存在
   */
  public boolean existsMac(String mac, String excludeCode) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM iot_device WHERE mac = ?");
    List<Object> args = new ArrayList<>();
    args.add(mac);
    if (StringUtils.hasText(excludeCode)) {
      sql.append(" AND code <> ?");
      args.add(excludeCode);
    }
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count != null && count > 0;
  }

  /**
   * 生成下一个设备编号（DEV-1001 递增）。
   *
   * @return 设备编号
   */
  public String nextDeviceCode() {
    Long max = jdbcTemplate.queryForObject("""
        SELECT COALESCE(MAX(CAST(SUBSTRING(code, 5) AS UNSIGNED)), 1000)
          FROM iot_device
         WHERE code LIKE 'DEV-%'
        """, Long.class);
    long next = (max == null ? 1000L : max) + 1;
    return String.format("DEV-%04d", next);
  }

  /**
   * 新增设备。
   *
   * @param code       设备编号
   * @param name       名称
   * @param mac        MAC
   * @param type       类型
   * @param parcelId   地块 id
   * @param parkId     园区 id
   * @param status     状态
   * @param accessTime 接入时间
   */
  public void insertDevice(String code, String name, String mac, String type, Long parcelId,
      Long parkId, String status, LocalDateTime accessTime) {
    jdbcTemplate.update("""
        INSERT INTO iot_device
            (tenant_id, code, name, mac, type, parcel_id, park_id, status, access_time)
        VALUES ('default', ?, ?, ?, ?, ?, ?, ?, ?)
        """, code, name, mac, type, parcelId, parkId, status, Timestamp.valueOf(accessTime));
  }

  /**
   * 更新设备基础信息。
   *
   * @param code     设备编号
   * @param name     名称
   * @param mac      MAC
   * @param type     类型
   * @param parcelId 地块 id
   * @param parkId   园区 id
   * @return 受影响行数
   */
  public int updateDevice(String code, String name, String mac, String type, Long parcelId,
      Long parkId) {
    return jdbcTemplate.update("""
        UPDATE iot_device
           SET name = ?, mac = ?, type = ?, parcel_id = ?, park_id = ?
         WHERE code = ?
        """, name, mac, type, parcelId, parkId, code);
  }

  /**
   * 删除设备。
   *
   * @param code 设备编号
   * @return 受影响行数
   */
  public int deleteByCode(String code) {
    return jdbcTemplate.update("DELETE FROM iot_device WHERE code = ?", code);
  }

  /**
   * 统计设备未完成的维修工单数量。
   *
   * @param deviceId 设备主键
   * @return 未完成工单数
   */
  public long countUnfinishedRepairs(long deviceId) {
    Long count = jdbcTemplate.queryForObject("""
        SELECT COUNT(*)
          FROM iot_repair_order
         WHERE device_id = ?
           AND status IN ('pending', 'assigned', 'repairing', 'verifying')
        """, Long.class, deviceId);
    return count == null ? 0 : count;
  }

  /**
   * 查询设备最新一条遥测。
   *
   * @param deviceId 设备主键
   * @return 遥测行
   */
  public Optional<SensorRow> findLatestSensor(long deviceId) {
    List<SensorRow> rows = jdbcTemplate.query("""
        SELECT temperature, humidity, soil_moisture, co2, light, reported_at
          FROM iot_sensor_data
         WHERE device_id = ?
         ORDER BY reported_at DESC
         LIMIT 1
        """, (resultSet, rowNum) -> new SensorRow(
        resultSet.getObject("temperature", Double.class),
        resultSet.getObject("humidity", Double.class),
        resultSet.getObject("soil_moisture", Double.class),
        resultSet.getObject("co2", Integer.class),
        resultSet.getObject("light", Integer.class),
        toLocalDateTime(resultSet.getTimestamp("reported_at"))
    ), deviceId);
    return rows.stream().findFirst();
  }

  /**
   * 查询设备近 2 小时遥测（以该设备最新上报时间为基准，便于演示数据展示）。
   *
   * @param deviceId 设备主键
   * @return 按时间升序的遥测行
   */
  public List<SensorRow> findRecentSensors(long deviceId) {
    return jdbcTemplate.query("""
        SELECT temperature, humidity, soil_moisture, co2, light, reported_at
          FROM iot_sensor_data
         WHERE device_id = ?
           AND reported_at >= COALESCE(
                 (SELECT MAX(reported_at) FROM iot_sensor_data WHERE device_id = ?),
                 NOW()) - INTERVAL 2 HOUR
         ORDER BY reported_at
        """, (resultSet, rowNum) -> new SensorRow(
        resultSet.getObject("temperature", Double.class),
        resultSet.getObject("humidity", Double.class),
        resultSet.getObject("soil_moisture", Double.class),
        resultSet.getObject("co2", Integer.class),
        resultSet.getObject("light", Integer.class),
        toLocalDateTime(resultSet.getTimestamp("reported_at"))
    ), deviceId, deviceId);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String status, String keyword) {
    if (StringUtils.hasText(status)) {
      sql.append(" AND d.status = ?");
      args.add(status.trim());
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (d.name LIKE ? OR d.mac LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
  }

  private LocalDateTime toLocalDateTime(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toLocalDateTime();
  }

  /**
   * 设备行。
   */
  public record DeviceRow(
      long id,
      String code,
      String name,
      String mac,
      String type,
      Long parcelId,
      String greenhouse,
      Long parkId,
      String status,
      LocalDateTime accessTime,
      LocalDateTime latestReportAt
  ) {
  }

  /**
   * 地块行。
   */
  public record ParcelRow(long id, String name, Long parkId) {
  }

  /**
   * 遥测行。
   */
  public record SensorRow(
      Double temperature,
      Double humidity,
      Double soilMoisture,
      Integer co2,
      Integer light,
      LocalDateTime reportedAt
  ) {
  }
}
