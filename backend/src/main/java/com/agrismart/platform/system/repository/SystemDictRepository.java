package com.agrismart.platform.system.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * 数据字典数据访问层。
 *
 * <p>对应接口设计报告 5.16：字典分类查询、字典项批量保存（新增/更新/删除）。</p>
 */
@Repository
public class SystemDictRepository {

  private final JdbcTemplate jdbcTemplate;

  public SystemDictRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 查询全部字典分类。
   *
   * @return 字典分类行
   */
  public List<TypeRow> findTypes() {
    return jdbcTemplate.query("SELECT id, code, name FROM sys_dict_type ORDER BY id",
        (resultSet, rowNum) -> new TypeRow(
            resultSet.getLong("id"),
            resultSet.getString("code"),
            resultSet.getString("name")
        ));
  }

  /**
   * 按分类编码查询字典类型。
   *
   * @param code 分类编码
   * @return 字典类型行
   */
  public Optional<TypeRow> findByCode(String code) {
    List<TypeRow> rows = jdbcTemplate.query(
        "SELECT id, code, name FROM sys_dict_type WHERE code = ?",
        (resultSet, rowNum) -> new TypeRow(
            resultSet.getLong("id"),
            resultSet.getString("code"),
            resultSet.getString("name")
        ), code);
    return rows.stream().findFirst();
  }

  /**
   * 新增字典类型。
   *
   * @param code 分类编码
   * @param name 分类名称
   * @return 字典类型行
   */
  public TypeRow createType(String code, String name) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement statement = connection.prepareStatement(
          "INSERT INTO sys_dict_type (tenant_id, name, code) VALUES ('default', ?, ?)",
          Statement.RETURN_GENERATED_KEYS);
      statement.setString(1, name);
      statement.setString(2, code);
      return statement;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return new TypeRow(key == null ? 0L : key.longValue(), code, name);
  }

  /**
   * 查询字典项。
   *
   * @param typeId 字典类型 id
   * @return 字典项行
   */
  public List<ItemRow> findItems(long typeId) {
    return jdbcTemplate.query("""
        SELECT id, label, value, sort, enabled
          FROM sys_dict_item
         WHERE type_id = ?
         ORDER BY sort, id
        """, (resultSet, rowNum) -> new ItemRow(
        resultSet.getLong("id"),
        resultSet.getString("label"),
        resultSet.getString("value"),
        resultSet.getInt("sort"),
        resultSet.getBoolean("enabled")
    ), typeId);
  }

  /**
   * 更新字典项。
   *
   * @param typeId  字典类型 id
   * @param id      字典项 id
   * @param label   展示文案
   * @param value   存储值
   * @param sort    排序号
   * @param enabled 是否启用
   * @return 受影响行数
   */
  public int updateItem(long typeId, long id, String label, String value, int sort,
      boolean enabled) {
    return jdbcTemplate.update("""
        UPDATE sys_dict_item
           SET label = ?, value = ?, sort = ?, enabled = ?
         WHERE id = ? AND type_id = ?
        """, label, value, sort, enabled, id, typeId);
  }

  /**
   * 新增字典项。
   *
   * @param typeId  字典类型 id
   * @param label   展示文案
   * @param value   存储值
   * @param sort    排序号
   * @param enabled 是否启用
   * @return 字典项 id
   */
  public long insertItem(long typeId, String label, String value, int sort, boolean enabled) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement statement = connection.prepareStatement("""
          INSERT INTO sys_dict_item (tenant_id, type_id, label, value, sort, enabled)
          VALUES ('default', ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      statement.setLong(1, typeId);
      statement.setString(2, label);
      statement.setString(3, value);
      statement.setInt(4, sort);
      statement.setBoolean(5, enabled);
      return statement;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  /**
   * 删除字典类型下不在保留列表中的字典项。
   *
   * @param typeId  字典类型 id
   * @param keepIds 保留的字典项 id
   */
  public void deleteItemsNotIn(long typeId, List<Long> keepIds) {
    if (keepIds == null || keepIds.isEmpty()) {
      jdbcTemplate.update("DELETE FROM sys_dict_item WHERE type_id = ?", typeId);
      return;
    }
    StringBuilder sql = new StringBuilder("DELETE FROM sys_dict_item WHERE type_id = ? AND id NOT IN (");
    sql.append("?,".repeat(keepIds.size()));
    sql.setLength(sql.length() - 1);
    sql.append(")");
    List<Object> args = new java.util.ArrayList<>();
    args.add(typeId);
    args.addAll(keepIds);
    jdbcTemplate.update(sql.toString(), args.toArray());
  }

  /**
   * 字典类型行。
   */
  public record TypeRow(long id, String code, String name) {
  }

  /**
   * 字典项行。
   */
  public record ItemRow(long id, String label, String value, int sort, boolean enabled) {
  }
}
