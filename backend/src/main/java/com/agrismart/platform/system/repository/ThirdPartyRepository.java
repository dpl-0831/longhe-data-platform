package com.agrismart.platform.system.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 第三方配置数据访问层。
 *
 * <p>对应接口设计报告 5.17、5.35 与 3.3：配置列表、保存与测试连接。</p>
 */
@Repository
public class ThirdPartyRepository {

  private final JdbcTemplate jdbcTemplate;

  public ThirdPartyRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 查询第三方配置列表。
   *
   * @param keyword 配置名称关键字，可为空
   * @param type    配置类型，可为空
   * @return 配置行
   */
  public List<ThirdPartyRow> findAll(String keyword, String type) {
    StringBuilder sql = new StringBuilder("""
        SELECT id, name, type, base_url, app_key, app_secret, enabled, updated_at
          FROM third_party_config
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND name LIKE ?");
      args.add("%" + keyword.trim() + "%");
    }
    if (StringUtils.hasText(type)) {
      sql.append(" AND type = ?");
      args.add(type.trim());
    }
    sql.append(" ORDER BY id");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> mapRow(resultSet),
        args.toArray());
  }

  /**
   * 按主键查询第三方配置。
   *
   * @param id 配置 id
   * @return 配置行
   */
  public Optional<ThirdPartyRow> findById(long id) {
    List<ThirdPartyRow> rows = jdbcTemplate.query("""
        SELECT id, name, type, base_url, app_key, app_secret, enabled, updated_at
          FROM third_party_config
         WHERE id = ?
        """, (resultSet, rowNum) -> mapRow(resultSet), id);
    return rows.stream().findFirst();
  }

  /**
   * 更新第三方配置。
   *
   * @param id        配置 id
   * @param name      名称
   * @param type      类型
   * @param baseUrl   接口基地址
   * @param appKey    应用 Key
   * @param appSecret 应用密钥
   * @param enabled   是否启用
   * @return 受影响行数
   */
  public int update(long id, String name, String type, String baseUrl, String appKey,
      String appSecret, boolean enabled) {
    return jdbcTemplate.update("""
        UPDATE third_party_config
           SET name = ?, type = ?, base_url = ?, app_key = ?, app_secret = ?, enabled = ?
         WHERE id = ?
        """, name, type, baseUrl, appKey, appSecret, enabled, id);
  }

  private ThirdPartyRow mapRow(java.sql.ResultSet resultSet) throws java.sql.SQLException {
    Timestamp updatedAt = resultSet.getTimestamp("updated_at");
    return new ThirdPartyRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("type"),
        resultSet.getString("base_url"),
        resultSet.getString("app_key"),
        resultSet.getString("app_secret"),
        resultSet.getBoolean("enabled"),
        updatedAt == null ? null : updatedAt.toLocalDateTime()
    );
  }

  /**
   * 第三方配置行。
   */
  public record ThirdPartyRow(
      long id,
      String name,
      String type,
      String baseUrl,
      String appKey,
      String appSecret,
      boolean enabled,
      LocalDateTime updatedAt
  ) {
  }
}
