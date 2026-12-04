package com.agrismart.platform.system.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 系统用户数据访问层。
 *
 * <p>对应接口设计报告 5.13、5.32 与 3.3：用户分页查询、新增、编辑、启停、
 * 重置密码与角色关联维护。</p>
 */
@Repository
public class SystemUserRepository {

  private static final String SELECT_COLUMNS = """
      SELECT u.id,
             u.username,
             u.name,
             u.phone,
             u.email,
             u.dept,
             u.enabled,
             u.created_at,
             u.updated_at,
             GROUP_CONCAT(r.name ORDER BY r.id SEPARATOR ',') AS role_names
        FROM sys_user u
        LEFT JOIN sys_user_role ur ON ur.user_id = u.id
        LEFT JOIN sys_role r ON r.id = ur.role_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public SystemUserRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计用户数量。
   *
   * @param keyword 用户名或姓名关键字
   * @param status  enabled/disabled，可为空
   * @return 总数
   */
  public long count(String keyword, String status) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM sys_user u WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, status);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0 : count;
  }

  /**
   * 分页查询用户。
   *
   * @param keyword 用户名或姓名关键字
   * @param status  enabled/disabled，可为空
   * @param offset  偏移量
   * @param size    每页条数
   * @return 用户行
   */
  public List<UserRow> findPage(String keyword, String status, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, status);
    sql.append(" GROUP BY u.id ORDER BY u.id LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> mapRow(resultSet),
        args.toArray());
  }

  /**
   * 按主键查询用户。
   *
   * @param id 用户 id
   * @return 用户行
   */
  public Optional<UserRow> findById(long id) {
    List<UserRow> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE u.id = ? GROUP BY u.id",
        (resultSet, rowNum) -> mapRow(resultSet), id);
    return rows.stream().findFirst();
  }

  /**
   * 判断用户名是否存在。
   *
   * @param username 用户名
   * @return 是否存在
   */
  public boolean existsUsername(String username) {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM sys_user WHERE username = ?", Long.class, username);
    return count != null && count > 0;
  }

  /**
   * 按角色名称查询角色。
   *
   * @param names 角色名称集合
   * @return 角色行
   */
  public List<RoleRow> findRolesByNames(List<String> names) {
    if (names == null || names.isEmpty()) {
      return List.of();
    }
    StringBuilder sql = new StringBuilder("SELECT id, code, name FROM sys_role WHERE name IN (");
    sql.append("?,".repeat(names.size()));
    sql.setLength(sql.length() - 1);
    sql.append(") ORDER BY id");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new RoleRow(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        resultSet.getString("name")
    ), names.toArray());
  }

  /**
   * 新增用户。
   *
   * @param username      用户名
   * @param passwordHash  BCrypt 密码哈希
   * @param name          姓名
   * @param phone         手机号
   * @param enabled       是否启用
   * @return 用户 id
   */
  public long insert(String username, String passwordHash, String name, String phone,
      boolean enabled) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement statement = connection.prepareStatement("""
          INSERT INTO sys_user (tenant_id, username, password, name, phone, enabled)
          VALUES ('default', ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      statement.setString(1, username);
      statement.setString(2, passwordHash);
      statement.setString(3, name);
      statement.setString(4, phone);
      statement.setBoolean(5, enabled);
      return statement;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  /**
   * 更新用户基础信息。
   *
   * @param id      用户 id
   * @param name    姓名
   * @param phone   手机号
   * @param enabled 是否启用
   * @return 受影响行数
   */
  public int updateInfo(long id, String name, String phone, boolean enabled) {
    return jdbcTemplate.update(
        "UPDATE sys_user SET name = ?, phone = ?, enabled = ? WHERE id = ?",
        name, phone, enabled, id);
  }

  /**
   * 更新用户启用状态。
   *
   * @param id      用户 id
   * @param enabled 是否启用
   * @return 受影响行数
   */
  public int updateEnabled(long id, boolean enabled) {
    return jdbcTemplate.update("UPDATE sys_user SET enabled = ? WHERE id = ?", enabled, id);
  }

  /**
   * 更新用户密码。
   *
   * @param id           用户 id
   * @param passwordHash BCrypt 密码哈希
   * @return 受影响行数
   */
  public int updatePassword(long id, String passwordHash) {
    return jdbcTemplate.update("UPDATE sys_user SET password = ? WHERE id = ?",
        passwordHash, id);
  }

  /**
   * 替换用户角色。
   *
   * @param userId  用户 id
   * @param roleIds 角色 id 集合
   */
  public void replaceRoles(long userId, List<Long> roleIds) {
    jdbcTemplate.update("DELETE FROM sys_user_role WHERE user_id = ?", userId);
    if (roleIds == null || roleIds.isEmpty()) {
      return;
    }
    List<Object[]> batch = roleIds.stream()
        .map(roleId -> new Object[] {"default", userId, roleId})
        .toList();
    jdbcTemplate.batchUpdate(
        "INSERT INTO sys_user_role (tenant_id, user_id, role_id) VALUES (?, ?, ?)", batch);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String keyword, String status) {
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (u.username LIKE ? OR u.name LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    if (StringUtils.hasText(status)) {
      sql.append(" AND u.enabled = ?");
      args.add("enabled".equalsIgnoreCase(status.trim()) ? 1 : 0);
    }
  }

  private UserRow mapRow(java.sql.ResultSet resultSet) throws java.sql.SQLException {
    Timestamp createdAt = resultSet.getTimestamp("created_at");
    Timestamp updatedAt = resultSet.getTimestamp("updated_at");
    return new UserRow(
        resultSet.getLong("id"),
        resultSet.getString("username"),
        resultSet.getString("name"),
        resultSet.getString("phone"),
        resultSet.getString("email"),
        resultSet.getString("dept"),
        resultSet.getBoolean("enabled"),
        createdAt == null ? null : createdAt.toLocalDateTime(),
        updatedAt == null ? null : updatedAt.toLocalDateTime(),
        resultSet.getString("role_names")
    );
  }

  /**
   * 用户行。
   */
  public record UserRow(
      long id,
      String username,
      String name,
      String phone,
      String email,
      String dept,
      boolean enabled,
      LocalDateTime createdAt,
      LocalDateTime updatedAt,
      String roleNames
  ) {
  }

  /**
   * 角色行。
   */
  public record RoleRow(long id, String code, String name) {
  }
}
