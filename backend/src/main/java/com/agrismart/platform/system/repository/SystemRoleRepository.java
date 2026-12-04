package com.agrismart.platform.system.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 角色与权限数据访问层。
 *
 * <p>对应接口设计报告 5.14、5.31：角色列表、角色菜单权限查询与保存。
 * 权限标识存放在 sys_menu.path，角色关联通过 sys_role_menu 维护。</p>
 */
@Repository
public class SystemRoleRepository {

  private final JdbcTemplate jdbcTemplate;

  public SystemRoleRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 查询全部角色及成员数。
   *
   * @return 角色行
   */
  public List<RoleRow> findAll() {
    return jdbcTemplate.query("""
        SELECT r.id, r.code, r.name, r.description, r.fixed,
               (SELECT COUNT(*) FROM sys_user_role ur WHERE ur.role_id = r.id) AS member_count
          FROM sys_role r
         ORDER BY r.id
        """, (resultSet, rowNum) -> mapRow(resultSet));
  }

  /**
   * 按主键查询角色。
   *
   * @param id 角色 id
   * @return 角色行
   */
  public Optional<RoleRow> findById(long id) {
    List<RoleRow> rows = jdbcTemplate.query("""
        SELECT r.id, r.code, r.name, r.description, r.fixed,
               (SELECT COUNT(*) FROM sys_user_role ur WHERE ur.role_id = r.id) AS member_count
          FROM sys_role r
         WHERE r.id = ?
        """, (resultSet, rowNum) -> mapRow(resultSet), id);
    return rows.stream().findFirst();
  }

  /**
   * 查询角色权限标识。
   *
   * @param roleId 角色 id
   * @return 权限标识列表
   */
  public List<String> findPerms(long roleId) {
    return jdbcTemplate.query("""
        SELECT m.path
          FROM sys_role_menu rm
          JOIN sys_menu m ON m.id = rm.menu_id
         WHERE rm.role_id = ? AND m.path IS NOT NULL
         ORDER BY m.sort, m.id
        """, (resultSet, rowNum) -> resultSet.getString("path"), roleId);
  }

  /**
   * 按权限标识查询菜单。
   *
   * @param paths 权限标识集合
   * @return 菜单行
   */
  public List<MenuRow> findMenusByPaths(List<String> paths) {
    if (paths == null || paths.isEmpty()) {
      return List.of();
    }
    StringBuilder sql = new StringBuilder("SELECT id, path FROM sys_menu WHERE path IN (");
    sql.append("?,".repeat(paths.size()));
    sql.setLength(sql.length() - 1);
    sql.append(") ORDER BY sort, id");
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new MenuRow(
        resultSet.getLong("id"),
        resultSet.getString("path")
    ), paths.toArray());
  }

  /**
   * 替换角色菜单权限。
   *
   * @param roleId  角色 id
   * @param menuIds 菜单 id 集合
   */
  public void replaceMenus(long roleId, List<Long> menuIds) {
    jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = ?", roleId);
    if (menuIds == null || menuIds.isEmpty()) {
      return;
    }
    List<Object[]> batch = menuIds.stream()
        .map(menuId -> new Object[] {"default", roleId, menuId})
        .toList();
    jdbcTemplate.batchUpdate(
        "INSERT INTO sys_role_menu (tenant_id, role_id, menu_id) VALUES (?, ?, ?)", batch);
  }

  private RoleRow mapRow(java.sql.ResultSet resultSet) throws java.sql.SQLException {
    return new RoleRow(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        resultSet.getString("name"),
        resultSet.getString("description"),
        resultSet.getBoolean("fixed"),
        resultSet.getLong("member_count")
    );
  }

  /**
   * 角色行。
   */
  public record RoleRow(
      long id,
      String code,
      String name,
      String description,
      boolean fixed,
      long memberCount
  ) {
  }

  /**
   * 菜单行。
   */
  public record MenuRow(long id, String path) {
  }
}
