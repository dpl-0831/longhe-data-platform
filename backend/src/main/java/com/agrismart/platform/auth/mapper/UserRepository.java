package com.agrismart.platform.auth.mapper;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 用户数据访问层。
 *
 * <p>登录场景只读取认证所需字段：账号、BCrypt 密码哈希、启用状态与角色编码；
 * 个人资料场景读取昵称、手机号、邮箱、部门与简介。</p>
 */
@Repository
public class UserRepository {

  /**
   * 按用户名查询用户与角色。
   *
   * <p>sys_user 与 sys_role 通过 sys_user_role 关联；一名用户存在多角色时
   * 取 id 最小的角色作为登录会话角色（当前四类账号均为一对一）。</p>
   */
  private static final String FIND_BY_USERNAME_SQL = """
      SELECT u.id,
             u.username,
             u.password,
             u.name,
             u.avatar,
             u.enabled,
             r.code AS role_code
        FROM sys_user u
        LEFT JOIN sys_user_role ur ON ur.user_id = u.id
        LEFT JOIN sys_role r ON r.id = ur.role_id
       WHERE u.username = ?
       ORDER BY r.id
       LIMIT 1
      """;

  private static final String FIND_PROFILE_BY_ID_SQL = """
      SELECT u.id,
             u.username,
             u.name,
             u.avatar,
             u.phone,
             u.email,
             u.dept,
             u.intro,
             r.code AS role_code
        FROM sys_user u
        LEFT JOIN sys_user_role ur ON ur.user_id = u.id
        LEFT JOIN sys_role r ON r.id = ur.role_id
       WHERE u.id = ?
       ORDER BY r.id
       LIMIT 1
      """;

  private final JdbcTemplate jdbcTemplate;

  public UserRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 按用户名查询登录所需用户信息。
   *
   * @param username 登录用户名
   * @return 用户数据，不存在时为空
   */
  public Optional<UserAuthRow> findByUsername(String username) {
    List<UserAuthRow> rows = jdbcTemplate.query(FIND_BY_USERNAME_SQL, (resultSet, rowNum) ->
        new UserAuthRow(
            resultSet.getLong("id"),
            resultSet.getString("username"),
            resultSet.getString("password"),
            resultSet.getString("name"),
            resultSet.getString("avatar"),
            resultSet.getBoolean("enabled"),
            resultSet.getString("role_code")
        ), username);
    return rows.stream().findFirst();
  }

  /**
   * 按用户 id 查询个人资料。
   *
   * @param userId 用户 id
   * @return 资料行，不存在时为空
   */
  public Optional<ProfileRow> findProfileById(long userId) {
    List<ProfileRow> rows = jdbcTemplate.query(FIND_PROFILE_BY_ID_SQL, (resultSet, rowNum) ->
        new ProfileRow(
            resultSet.getLong("id"),
            resultSet.getString("username"),
            resultSet.getString("name"),
            resultSet.getString("avatar"),
            resultSet.getString("phone"),
            resultSet.getString("email"),
            resultSet.getString("dept"),
            resultSet.getString("intro"),
            resultSet.getString("role_code")
        ), userId);
    return rows.stream().findFirst();
  }

  /**
   * 查询密码哈希。
   *
   * @param userId 用户 id
   * @return BCrypt 哈希，不存在时为空
   */
  public Optional<String> findPasswordHash(long userId) {
    List<String> rows = jdbcTemplate.query("SELECT password FROM sys_user WHERE id = ?",
        (resultSet, rowNum) -> resultSet.getString("password"), userId);
    return rows.stream().findFirst();
  }

  /**
   * 查询最近登录时间。
   *
   * @param userId 用户 id
   * @return 最近登录时间，无记录时为空
   */
  public Optional<LocalDateTime> findLastLogin(long userId) {
    List<Timestamp> rows = jdbcTemplate.query("""
        SELECT MAX(created_at) AS last_login
          FROM sys_log
         WHERE operator_id = ?
           AND module = '认证与权限'
           AND content LIKE '%登录%'
        """, (resultSet, rowNum) -> resultSet.getTimestamp("last_login"), userId);
    return rows.stream().filter(timestamp -> timestamp != null)
        .map(Timestamp::toLocalDateTime)
        .findFirst();
  }

  /**
   * 更新个人资料。
   *
   * @param userId   用户 id
   * @param nickname 昵称（写入 sys_user.name）
   * @param phone    手机号
   * @param email    邮箱
   * @param dept     所属部门
   * @param intro    个人简介
   * @return 受影响行数
   */
  public int updateProfile(long userId, String nickname, String phone, String email,
      String dept, String intro) {
    return jdbcTemplate.update("""
        UPDATE sys_user
           SET name = ?, phone = ?, email = ?, dept = ?, intro = ?, updated_at = NOW()
         WHERE id = ?
        """, nickname, phone, email, dept, intro, userId);
  }

  /**
   * 更新密码哈希。
   *
   * @param userId       用户 id
   * @param passwordHash 新的 BCrypt 哈希
   * @return 受影响行数
   */
  public int updatePassword(long userId, String passwordHash) {
    return jdbcTemplate.update("""
        UPDATE sys_user
           SET password = ?, updated_at = NOW()
         WHERE id = ?
        """, passwordHash, userId);
  }

  /**
   * 更新头像地址。
   *
   * @param userId    用户 id
   * @param avatarUrl 头像访问地址
   * @return 受影响行数
   */
  public int updateAvatar(long userId, String avatarUrl) {
    return jdbcTemplate.update("""
        UPDATE sys_user
           SET avatar = ?, updated_at = NOW()
         WHERE id = ?
        """, avatarUrl, userId);
  }

  /**
   * 个人资料数据行。
   *
   * @param id       用户 id
   * @param username 登录账号
   * @param name     昵称（sys_user.name）
   * @param avatar   头像 URL
   * @param phone    手机号
   * @param email    邮箱
   * @param dept     所属部门
   * @param intro    个人简介
   * @param roleCode 角色编码
   */
  public record ProfileRow(
      long id,
      String username,
      String name,
      String avatar,
      String phone,
      String email,
      String dept,
      String intro,
      String roleCode
  ) {
  }
}

