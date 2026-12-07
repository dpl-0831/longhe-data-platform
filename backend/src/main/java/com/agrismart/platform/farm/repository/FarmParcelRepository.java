package com.agrismart.platform.farm.repository;

import com.agrismart.platform.farm.vo.ParcelVO;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 地块数据访问层。
 *
 * <p>对应数据库 farm_parcel：分页查询、编号唯一性校验、园区/负责人名称补全
 * 与地块增删改。所属园区与负责人通过逻辑外键关联 farm_park、sys_user。</p>
 */
@Repository
public class FarmParcelRepository {

  private static final String SELECT_COLUMNS = """
      SELECT p.id,
             p.code,
             p.name,
             p.park_id,
             k.name AS park_name,
             p.location,
             p.area,
             p.soil,
             p.crop,
             p.period_start,
             p.period_end,
             p.status,
             p.owner_id,
             u.name AS owner_name,
             p.remark
        FROM farm_parcel p
        LEFT JOIN farm_park k ON k.id = p.park_id
        LEFT JOIN sys_user u ON u.id = p.owner_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public FarmParcelRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计地块数量。
   *
   * @param status  状态，可为空
   * @param keyword 编号/名称/位置关键字，可为空
   * @param parkId  园区 id，可为空
   * @return 总数
   */
  public long count(String status, String keyword, Long parkId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_parcel p WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword, parkId);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询地块。
   *
   * @param status  状态，可为空
   * @param keyword 编号/名称/位置关键字，可为空
   * @param parkId  园区 id，可为空
   * @param offset  偏移量
   * @param size    每页条数
   * @return 地块记录
   */
  public List<ParcelVO> find(String status, String keyword, Long parkId, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword, parkId);
    sql.append(" ORDER BY p.id LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new ParcelVO(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        resultSet.getString("name"),
        resultSet.getObject("park_id", Long.class),
        resultSet.getString("park_name"),
        resultSet.getString("location"),
        resultSet.getObject("area", BigDecimal.class),
        resultSet.getString("soil"),
        resultSet.getString("crop"),
        toDateString(resultSet.getObject("period_start", LocalDate.class)),
        toDateString(resultSet.getObject("period_end", LocalDate.class)),
        resultSet.getString("status"),
        resultSet.getObject("owner_id", Long.class),
        resultSet.getString("owner_name"),
        resultSet.getString("remark")
    ), args.toArray());
  }

  /**
   * 按 id 查询地块。
   *
   * @param id 地块 id
   * @return 地块记录
   */
  public Optional<ParcelVO> findById(long id) {
    List<ParcelVO> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE p.id = ?",
        (resultSet, rowNum) -> new ParcelVO(
            resultSet.getLong("id"),
            resultSet.getString("code"),
            resultSet.getString("name"),
            resultSet.getObject("park_id", Long.class),
            resultSet.getString("park_name"),
            resultSet.getString("location"),
            resultSet.getObject("area", BigDecimal.class),
            resultSet.getString("soil"),
            resultSet.getString("crop"),
            toDateString(resultSet.getObject("period_start", LocalDate.class)),
            toDateString(resultSet.getObject("period_end", LocalDate.class)),
            resultSet.getString("status"),
            resultSet.getObject("owner_id", Long.class),
            resultSet.getString("owner_name"),
            resultSet.getString("remark")
        ), id);
    return rows.stream().findFirst();
  }

  /**
   * 判断地块编号是否被占用。
   *
   * @param code      地块编号
   * @param excludeId 排除的地块 id，可为空
   * @return 是否存在
   */
  public boolean existsCode(String code, Long excludeId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_parcel WHERE code = ?");
    List<Object> args = new ArrayList<>();
    args.add(code);
    if (excludeId != null) {
      sql.append(" AND id <> ?");
      args.add(excludeId);
    }
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count != null && count > 0;
  }

  /**
   * 判断园区是否存在。
   *
   * @param parkId 园区 id
   * @return 是否存在
   */
  public boolean existsPark(long parkId) {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM farm_park WHERE id = ?", Long.class, parkId);
    return count != null && count > 0;
  }

  /**
   * 生成下一个地块编号（DK-001 递增）。
   *
   * @return 地块编号
   */
  public String nextCode() {
    Long max = jdbcTemplate.queryForObject("""
        SELECT COALESCE(MAX(CAST(SUBSTRING(code, 4) AS UNSIGNED)), 0)
          FROM farm_parcel
         WHERE code LIKE 'DK-%'
        """, Long.class);
    long next = (max == null ? 0L : max) + 1;
    return String.format("DK-%03d", next);
  }

  /**
   * 新增地块。
   *
   * @param code        地块编号
   * @param name        地块名称
   * @param parkId      园区 id
   * @param location    位置描述
   * @param area        面积
   * @param soil        土壤类型
   * @param crop        作物
   * @param periodStart 周期开始
   * @param periodEnd   周期结束
   * @param status      状态
   * @param ownerId     负责人 id
   * @param remark      备注
   * @return 新增地块 id
   */
  public long insert(String code, String name, long parkId, String location, BigDecimal area,
      String soil, String crop, LocalDate periodStart, LocalDate periodEnd, String status,
      Long ownerId, String remark) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement ps = connection.prepareStatement("""
          INSERT INTO farm_parcel
              (tenant_id, code, name, park_id, location, area, soil, crop,
               period_start, period_end, status, owner_id, remark)
          VALUES ('default', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      ps.setString(1, code);
      ps.setString(2, name);
      ps.setLong(3, parkId);
      ps.setString(4, location);
      ps.setBigDecimal(5, area);
      ps.setString(6, soil);
      ps.setString(7, crop);
      ps.setDate(8, toSqlDate(periodStart));
      ps.setDate(9, toSqlDate(periodEnd));
      ps.setString(10, status);
      if (ownerId == null) {
        ps.setNull(11, java.sql.Types.BIGINT);
      } else {
        ps.setLong(11, ownerId);
      }
      ps.setString(12, remark);
      return ps;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  /**
   * 更新地块。
   *
   * @param id          地块 id
   * @param code        地块编号
   * @param name        地块名称
   * @param parkId      园区 id
   * @param location    位置描述
   * @param area        面积
   * @param soil        土壤类型
   * @param crop        作物
   * @param periodStart 周期开始
   * @param periodEnd   周期结束
   * @param status      状态
   * @param ownerId     负责人 id
   * @param remark      备注
   * @return 受影响行数
   */
  public int update(long id, String code, String name, long parkId, String location,
      BigDecimal area, String soil, String crop, LocalDate periodStart, LocalDate periodEnd,
      String status, Long ownerId, String remark) {
    return jdbcTemplate.update("""
        UPDATE farm_parcel
           SET code = ?, name = ?, park_id = ?, location = ?, area = ?, soil = ?, crop = ?,
               period_start = ?, period_end = ?, status = ?, owner_id = ?, remark = ?
         WHERE id = ?
        """, code, name, parkId, location, area, soil, crop, toSqlDate(periodStart),
        toSqlDate(periodEnd), status, ownerId, remark, id);
  }

  /**
   * 删除地块。
   *
   * @param id 地块 id
   * @return 受影响行数
   */
  public int deleteById(long id) {
    return jdbcTemplate.update("DELETE FROM farm_parcel WHERE id = ?", id);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String status, String keyword,
      Long parkId) {
    if (StringUtils.hasText(status)) {
      sql.append(" AND p.status = ?");
      args.add(status.trim());
    }
    if (parkId != null) {
      sql.append(" AND p.park_id = ?");
      args.add(parkId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (p.code LIKE ? OR p.name LIKE ? OR p.location LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
      args.add(like);
    }
  }

  private String toDateString(LocalDate value) {
    return value == null ? "" : value.toString();
  }

  private Date toSqlDate(LocalDate value) {
    return value == null ? null : Date.valueOf(value);
  }
}
