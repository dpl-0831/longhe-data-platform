package com.agrismart.platform.farm.repository;

import com.agrismart.platform.farm.vo.StaffVO;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 员工档案数据访问层。
 *
 * <p>对应数据库 farm_staff：分页查询、工号唯一性校验、所属园区名称补全与增删改。
 * 农户登录用户与员工档案通过 sys_user.phone = farm_staff.phone 建立映射。</p>
 */
@Repository
public class FarmStaffRepository {

  private static final String SELECT_COLUMNS = """
      SELECT s.id,
             s.no,
             s.name,
             s.post,
             s.park_id,
             k.name AS park_name,
             s.phone,
             s.month_hours,
             s.status
        FROM farm_staff s
        LEFT JOIN farm_park k ON k.id = s.park_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public FarmStaffRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计员工数量。
   *
   * @param status  状态，可为空
   * @param post    岗位，可为空
   * @param keyword 工号/姓名/手机号关键字，可为空
   * @param parkId  园区 id，可为空
   * @return 总数
   */
  public long count(String status, String post, String keyword, Long parkId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_staff s WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, post, keyword, parkId);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询员工。
   *
   * @param status  状态，可为空
   * @param post    岗位，可为空
   * @param keyword 关键字，可为空
   * @param parkId  园区 id，可为空
   * @param offset  偏移量
   * @param size    每页条数
   * @return 员工记录
   */
  public List<StaffVO> find(String status, String post, String keyword, Long parkId, int offset,
      int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, post, keyword, parkId);
    sql.append(" ORDER BY s.id LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new StaffVO(
        resultSet.getLong("id"),
        resultSet.getString("no"),
        resultSet.getString("name"),
        resultSet.getString("post"),
        resultSet.getObject("park_id", Long.class),
        resultSet.getString("park_name"),
        resultSet.getString("phone"),
        resultSet.getObject("month_hours", BigDecimal.class),
        resultSet.getString("status")
    ), args.toArray());
  }

  /**
   * 按 id 查询员工。
   *
   * @param id 员工 id
   * @return 员工记录
   */
  public Optional<StaffVO> findById(long id) {
    List<StaffVO> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE s.id = ?",
        (resultSet, rowNum) -> new StaffVO(
            resultSet.getLong("id"),
            resultSet.getString("no"),
            resultSet.getString("name"),
            resultSet.getString("post"),
            resultSet.getObject("park_id", Long.class),
            resultSet.getString("park_name"),
            resultSet.getString("phone"),
            resultSet.getObject("month_hours", BigDecimal.class),
            resultSet.getString("status")
        ), id);
    return rows.stream().findFirst();
  }

  /**
   * 按登录用户 id 查询对应员工档案 id（手机号映射）。
   *
   * @param userId sys_user.id
   * @return farm_staff.id，未匹配时为空
   */
  public Optional<Long> findStaffIdByUserId(long userId) {
    List<Long> rows = jdbcTemplate.query("""
        SELECT s.id
          FROM farm_staff s
          JOIN sys_user u ON u.phone = s.phone
         WHERE u.id = ?
         LIMIT 1
        """, (resultSet, rowNum) -> resultSet.getLong("id"), userId);
    return rows.stream().findFirst();
  }

  /**
   * 判断工号是否被占用。
   *
   * @param no        工号
   * @param excludeId 排除的员工 id，可为空
   * @return 是否存在
   */
  public boolean existsNo(String no, Long excludeId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_staff WHERE no = ?");
    List<Object> args = new ArrayList<>();
    args.add(no);
    if (excludeId != null) {
      sql.append(" AND id <> ?");
      args.add(excludeId);
    }
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count != null && count > 0;
  }

  /**
   * 生成下一个工号（YG-001 递增）。
   *
   * @return 工号
   */
  public String nextNo() {
    Long max = jdbcTemplate.queryForObject("""
        SELECT COALESCE(MAX(CAST(SUBSTRING(no, 4) AS UNSIGNED)), 0)
          FROM farm_staff
         WHERE no LIKE 'YG-%'
        """, Long.class);
    long next = (max == null ? 0L : max) + 1;
    return String.format("YG-%03d", next);
  }

  /**
   * 新增员工。
   *
   * @param no         工号
   * @param name       姓名
   * @param post       岗位
   * @param parkId     园区 id
   * @param phone      手机号
   * @param monthHours 本月工时
   * @param status     状态
   * @return 新增员工 id
   */
  public long insert(String no, String name, String post, long parkId, String phone,
      BigDecimal monthHours, String status) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement ps = connection.prepareStatement("""
          INSERT INTO farm_staff (tenant_id, no, name, post, park_id, phone, month_hours, status)
          VALUES ('default', ?, ?, ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      ps.setString(1, no);
      ps.setString(2, name);
      ps.setString(3, post);
      ps.setLong(4, parkId);
      ps.setString(5, phone);
      ps.setBigDecimal(6, monthHours);
      ps.setString(7, status);
      return ps;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  /**
   * 更新员工。
   *
   * @param id         员工 id
   * @param no         工号
   * @param name       姓名
   * @param post       岗位
   * @param parkId     园区 id
   * @param phone      手机号
   * @param monthHours 本月工时
   * @param status     状态
   * @return 受影响行数
   */
  public int update(long id, String no, String name, String post, long parkId, String phone,
      BigDecimal monthHours, String status) {
    return jdbcTemplate.update("""
        UPDATE farm_staff
           SET no = ?, name = ?, post = ?, park_id = ?, phone = ?, month_hours = ?, status = ?
         WHERE id = ?
        """, no, name, post, parkId, phone, monthHours, status, id);
  }

  /**
   * 删除员工。
   *
   * @param id 员工 id
   * @return 受影响行数
   */
  public int deleteById(long id) {
    return jdbcTemplate.update("DELETE FROM farm_staff WHERE id = ?", id);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String status, String post,
      String keyword, Long parkId) {
    if (StringUtils.hasText(status)) {
      sql.append(" AND s.status = ?");
      args.add(status.trim());
    }
    if (StringUtils.hasText(post)) {
      sql.append(" AND s.post = ?");
      args.add(post.trim());
    }
    if (parkId != null) {
      sql.append(" AND s.park_id = ?");
      args.add(parkId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (s.no LIKE ? OR s.name LIKE ? OR s.phone LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
      args.add(like);
    }
  }
}
