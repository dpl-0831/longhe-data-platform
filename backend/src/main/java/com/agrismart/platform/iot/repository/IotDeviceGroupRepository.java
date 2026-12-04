package com.agrismart.platform.iot.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 设备分组数据访问层。
 *
 * <p>对应接口设计报告 5.11、5.29。分组与设备通过 iot_device.group_id 关联，
 * 联动策略通过策略的执行设备归属到分组。</p>
 */
@Repository
public class IotDeviceGroupRepository {

  private final JdbcTemplate jdbcTemplate;

  public IotDeviceGroupRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 查询分组列表。
   *
   * @param keyword 分组名称关键字，可为空
   * @return 分组行
   */
  public List<GroupRow> findAll(String keyword) {
    StringBuilder sql = new StringBuilder("""
        SELECT g.id,
               g.name,
               g.updated_at,
               (SELECT COUNT(*) FROM iot_device d WHERE d.group_id = g.id) AS device_count,
               EXISTS(SELECT 1
                        FROM iot_strategy s
                        JOIN iot_device d2 ON d2.id = s.action_device_id
                       WHERE d2.group_id = g.id AND s.enabled = 1) AS strategy_enabled
          FROM iot_device_group g
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND g.name LIKE ?");
      args.add("%" + keyword.trim() + "%");
    }
    sql.append(" ORDER BY g.sort, g.id");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new GroupRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getTimestamp("updated_at").toLocalDateTime(),
        resultSet.getLong("device_count"),
        resultSet.getBoolean("strategy_enabled")
    ), args.toArray());
  }

  /**
   * 按主键查询分组详情。
   *
   * @param id 分组 id
   * @return 分组详情行
   */
  public Optional<GroupDetailRow> findById(long id) {
    List<GroupDetailRow> rows = jdbcTemplate.query("""
        SELECT g.id, g.name, g.updated_at,
               pa.name AS greenhouse,
               pk.name AS park
          FROM iot_device_group g
          LEFT JOIN farm_parcel pa ON pa.id = g.parcel_id
          LEFT JOIN farm_park pk ON pk.id = pa.park_id
         WHERE g.id = ?
        """, (resultSet, rowNum) -> new GroupDetailRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("greenhouse"),
        resultSet.getString("park"),
        resultSet.getTimestamp("updated_at").toLocalDateTime()
    ), id);
    return rows.stream().findFirst();
  }

  /**
   * 查询分组的设备编号。
   *
   * @param groupId 分组 id
   * @return 设备编号列表
   */
  public List<String> findDeviceCodes(long groupId) {
    return jdbcTemplate.query("""
        SELECT code FROM iot_device WHERE group_id = ? ORDER BY id
        """, (resultSet, rowNum) -> resultSet.getString("code"), groupId);
  }

  /**
   * 查询分组关联的联动策略（取启用优先、id 最小的一条）。
   *
   * @param groupId 分组 id
   * @return 策略行
   */
  public Optional<StrategyRow> findStrategy(long groupId) {
    List<StrategyRow> rows = jdbcTemplate.query("""
        SELECT s.id, s.name, s.trigger_metric, s.trigger_operator, s.trigger_value,
               s.action_command, s.enabled, s.updated_at
          FROM iot_strategy s
          JOIN iot_device d ON d.id = s.action_device_id
         WHERE d.group_id = ?
         ORDER BY s.enabled DESC, s.id
         LIMIT 1
        """, (resultSet, rowNum) -> new StrategyRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("trigger_metric"),
        resultSet.getString("trigger_operator"),
        resultSet.getObject("trigger_value", Double.class),
        resultSet.getString("action_command"),
        resultSet.getBoolean("enabled"),
        resultSet.getTimestamp("updated_at").toLocalDateTime()
    ), groupId);
    return rows.stream().findFirst();
  }

  /**
   * 分组列表行。
   */
  public record GroupRow(
      long id,
      String name,
      LocalDateTime updatedAt,
      long deviceCount,
      boolean strategyEnabled
  ) {
  }

  /**
   * 分组详情行。
   */
  public record GroupDetailRow(
      long id,
      String name,
      String greenhouse,
      String park,
      LocalDateTime updatedAt
  ) {
  }

  /**
   * 联动策略行。
   */
  public record StrategyRow(
      long id,
      String name,
      String metric,
      String operator,
      Double threshold,
      String command,
      boolean enabled,
      LocalDateTime updatedAt
  ) {
  }

  private LocalDateTime toLocalDateTime(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toLocalDateTime();
  }
}
