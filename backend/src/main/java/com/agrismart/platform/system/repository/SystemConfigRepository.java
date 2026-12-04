package com.agrismart.platform.system.repository;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 系统参数数据访问层。
 *
 * <p>对应接口设计报告 5.3、5.34：参数键由数据库预置，接口仅支持查询与修改。</p>
 */
@Repository
public class SystemConfigRepository {

  private final JdbcTemplate jdbcTemplate;

  public SystemConfigRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 查询系统参数列表。
   *
   * @param keyword 参数键或说明关键字，可为空
   * @return 参数行
   */
  public List<ConfigRow> findAll(String keyword) {
    StringBuilder sql = new StringBuilder("""
        SELECT config_key, config_value, description, updated_at
          FROM sys_config
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (config_key LIKE ? OR description LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    sql.append(" ORDER BY id");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> mapRow(resultSet),
        args.toArray());
  }

  /**
   * 按参数键查询。
   *
   * @param configKey 参数键
   * @return 参数行
   */
  public Optional<ConfigRow> findByKey(String configKey) {
    List<ConfigRow> rows = jdbcTemplate.query("""
        SELECT config_key, config_value, description, updated_at
          FROM sys_config
         WHERE config_key = ?
        """, (resultSet, rowNum) -> mapRow(resultSet), configKey);
    return rows.stream().findFirst();
  }

  /**
   * 更新参数值与说明。
   *
   * @param configKey   参数键
   * @param configValue 参数值
   * @param description 说明
   * @return 受影响行数
   */
  public int update(String configKey, String configValue, String description) {
    return jdbcTemplate.update(
        "UPDATE sys_config SET config_value = ?, description = ? WHERE config_key = ?",
        configValue, description, configKey);
  }

  private ConfigRow mapRow(java.sql.ResultSet resultSet) throws java.sql.SQLException {
    Timestamp updatedAt = resultSet.getTimestamp("updated_at");
    return new ConfigRow(
        resultSet.getString("config_key"),
        resultSet.getString("config_value"),
        resultSet.getString("description"),
        updatedAt == null ? null : updatedAt.toLocalDateTime()
    );
  }

  /**
   * 系统参数行。
   */
  public record ConfigRow(
      String configKey,
      String configValue,
      String description,
      java.time.LocalDateTime updatedAt
  ) {
  }
}
