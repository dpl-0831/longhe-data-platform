package com.agrismart.platform.monitor.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 摄像头数据访问层。
 *
 * <p>对应接口设计报告 5.22、5.23：摄像头分组与列表查询、云台控制前的
 * 在线状态校验。</p>
 */
@Repository
public class MonitorRepository {

  private final JdbcTemplate jdbcTemplate;

  public MonitorRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 查询全部摄像头分组。
   *
   * @return 分组行
   */
  public List<CameraGroupRow> findGroups() {
    return jdbcTemplate.query("SELECT id, name FROM iot_camera_group ORDER BY id",
        (resultSet, rowNum) -> new CameraGroupRow(
            resultSet.getLong("id"),
            resultSet.getString("name")
        ));
  }

  /**
   * 查询摄像头列表。
   *
   * @param groupId 分组 id，可为空
   * @param keyword 名称关键字，可为空
   * @param online  在线状态，可为空
   * @return 摄像头行
   */
  public List<CameraRow> findCameras(Long groupId, String keyword, Boolean online) {
    StringBuilder sql = new StringBuilder("""
        SELECT c.id, c.name, c.online, g.name AS group_name
          FROM iot_camera c
          JOIN iot_camera_group g ON g.id = c.group_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    if (groupId != null) {
      sql.append(" AND c.group_id = ?");
      args.add(groupId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND c.name LIKE ?");
      args.add("%" + keyword.trim() + "%");
    }
    if (online != null) {
      sql.append(" AND c.online = ?");
      args.add(online ? 1 : 0);
    }
    sql.append(" ORDER BY c.id");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new CameraRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getBoolean("online"),
        resultSet.getString("group_name")
    ), args.toArray());
  }

  /**
   * 按主键查询摄像头。
   *
   * @param id 摄像头 id
   * @return 摄像头行
   */
  public Optional<CameraRow> findById(long id) {
    List<CameraRow> rows = jdbcTemplate.query("""
        SELECT c.id, c.name, c.online, g.name AS group_name
          FROM iot_camera c
          JOIN iot_camera_group g ON g.id = c.group_id
         WHERE c.id = ?
        """, (resultSet, rowNum) -> new CameraRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getBoolean("online"),
        resultSet.getString("group_name")
    ), id);
    return rows.stream().findFirst();
  }

  /**
   * 统计摄像头总数。
   *
   * @return 总数
   */
  public long countAll() {
    Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM iot_camera", Long.class);
    return count == null ? 0 : count;
  }

  /**
   * 统计在线摄像头数量。
   *
   * @return 在线数
   */
  public long countOnline() {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM iot_camera WHERE online = 1", Long.class);
    return count == null ? 0 : count;
  }

  /**
   * 摄像头分组行。
   */
  public record CameraGroupRow(long id, String name) {
  }

  /**
   * 摄像头行。
   */
  public record CameraRow(long id, String name, boolean online, String groupName) {
  }
}
