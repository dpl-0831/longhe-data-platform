package com.agrismart.platform.farm.repository;

import com.agrismart.platform.farm.vo.PlanVO;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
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
 * 农事计划数据访问层。
 *
 * <p>对应数据库 farm_plan：分页查询、详情、关联地块/负责人名称补全与增删改。
 * 计划状态 pending/doing/done 由下达动作推进：下达后变为 doing。</p>
 */
@Repository
public class FarmPlanRepository {

  private static final String SELECT_COLUMNS = """
      SELECT pl.id,
             pl.name,
             pl.type,
             pl.parcel_id,
             p.name AS parcel_name,
             pl.crop,
             pl.plan_date,
             pl.owner_id,
             u.name AS owner_name,
             pl.status,
             pl.material,
             pl.frequency,
             pl.remark,
             pl.created_at
        FROM farm_plan pl
        LEFT JOIN farm_parcel p ON p.id = pl.parcel_id
        LEFT JOIN sys_user u ON u.id = pl.owner_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public FarmPlanRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计计划数量。
   *
   * @param status    状态，可为空
   * @param keyword   名称/类型/农资关键字，可为空
   * @param parcelId  地块 id，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 总数
   */
  public long count(String status, String keyword, Long parcelId, LocalDate startDate,
      LocalDate endDate) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_plan pl WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword, parcelId, startDate, endDate);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询计划。
   *
   * @param status    状态，可为空
   * @param keyword   关键字，可为空
   * @param parcelId  地块 id，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @param offset    偏移量
   * @param size      每页条数
   * @return 计划记录
   */
  public List<PlanVO> find(String status, String keyword, Long parcelId, LocalDate startDate,
      LocalDate endDate, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword, parcelId, startDate, endDate);
    sql.append(" ORDER BY pl.plan_date DESC, pl.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new PlanVO(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("type"),
        resultSet.getObject("parcel_id", Long.class),
        resultSet.getString("parcel_name"),
        resultSet.getString("crop"),
        toDateString(resultSet.getObject("plan_date", LocalDate.class)),
        resultSet.getObject("owner_id", Long.class),
        resultSet.getString("owner_name"),
        resultSet.getString("status"),
        resultSet.getString("material"),
        resultSet.getString("frequency"),
        resultSet.getString("remark"),
        toDateTimeString(resultSet.getTimestamp("created_at"))
    ), args.toArray());
  }

  /**
   * 按 id 查询计划。
   *
   * @param id 计划 id
   * @return 计划记录
   */
  public Optional<PlanVO> findById(long id) {
    List<PlanVO> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE pl.id = ?",
        (resultSet, rowNum) -> new PlanVO(
            resultSet.getLong("id"),
            resultSet.getString("name"),
            resultSet.getString("type"),
            resultSet.getObject("parcel_id", Long.class),
            resultSet.getString("parcel_name"),
            resultSet.getString("crop"),
            toDateString(resultSet.getObject("plan_date", LocalDate.class)),
            resultSet.getObject("owner_id", Long.class),
            resultSet.getString("owner_name"),
            resultSet.getString("status"),
            resultSet.getString("material"),
            resultSet.getString("frequency"),
            resultSet.getString("remark"),
            toDateTimeString(resultSet.getTimestamp("created_at"))
        ), id);
    return rows.stream().findFirst();
  }

  /**
   * 新增计划。
   *
   * @param name      计划名称
   * @param type      计划类型
   * @param parcelId  地块 id
   * @param crop      作物
   * @param planDate  计划日期
   * @param ownerId   负责人 id
   * @param status    状态
   * @param material  关联农资
   * @param frequency 频率
   * @param remark    备注
   * @return 新增计划 id
   */
  public long insert(String name, String type, long parcelId, String crop, LocalDate planDate,
      Long ownerId, String status, String material, String frequency, String remark) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement ps = connection.prepareStatement("""
          INSERT INTO farm_plan
              (tenant_id, name, type, parcel_id, crop, plan_date, owner_id, status,
               material, frequency, remark)
          VALUES ('default', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      ps.setString(1, name);
      ps.setString(2, type);
      ps.setLong(3, parcelId);
      ps.setString(4, crop);
      ps.setDate(5, Date.valueOf(planDate));
      if (ownerId == null) {
        ps.setNull(6, java.sql.Types.BIGINT);
      } else {
        ps.setLong(6, ownerId);
      }
      ps.setString(7, status);
      ps.setString(8, material);
      ps.setString(9, frequency);
      ps.setString(10, remark);
      return ps;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  /**
   * 更新计划。
   *
   * @param id        计划 id
   * @param name      计划名称
   * @param type      计划类型
   * @param parcelId  地块 id
   * @param crop      作物
   * @param planDate  计划日期
   * @param ownerId   负责人 id
   * @param status    状态
   * @param material  关联农资
   * @param frequency 频率
   * @param remark    备注
   * @return 受影响行数
   */
  public int update(long id, String name, String type, long parcelId, String crop,
      LocalDate planDate, Long ownerId, String status, String material, String frequency,
      String remark) {
    return jdbcTemplate.update("""
        UPDATE farm_plan
           SET name = ?, type = ?, parcel_id = ?, crop = ?, plan_date = ?, owner_id = ?,
               status = ?, material = ?, frequency = ?, remark = ?
         WHERE id = ?
        """, name, type, parcelId, crop, Date.valueOf(planDate), ownerId, status, material,
        frequency, remark, id);
  }

  /**
   * 更新计划状态。
   *
   * @param id     计划 id
   * @param status 状态
   * @return 受影响行数
   */
  public int updateStatus(long id, String status) {
    return jdbcTemplate.update("UPDATE farm_plan SET status = ? WHERE id = ?", status, id);
  }

  /**
   * 删除计划。
   *
   * @param id 计划 id
   * @return 受影响行数
   */
  public int deleteById(long id) {
    return jdbcTemplate.update("DELETE FROM farm_plan WHERE id = ?", id);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String status, String keyword,
      Long parcelId, LocalDate startDate, LocalDate endDate) {
    if (StringUtils.hasText(status)) {
      sql.append(" AND pl.status = ?");
      args.add(status.trim());
    }
    if (parcelId != null) {
      sql.append(" AND pl.parcel_id = ?");
      args.add(parcelId);
    }
    if (startDate != null) {
      sql.append(" AND pl.plan_date >= ?");
      args.add(Date.valueOf(startDate));
    }
    if (endDate != null) {
      sql.append(" AND pl.plan_date <= ?");
      args.add(Date.valueOf(endDate));
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (pl.name LIKE ? OR pl.type LIKE ? OR pl.material LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
      args.add(like);
    }
  }

  private String toDateString(LocalDate value) {
    return value == null ? "" : value.toString();
  }

  private String toDateTimeString(Timestamp value) {
    if (value == null) {
      return "";
    }
    LocalDateTime time = value.toLocalDateTime();
    return time.format(com.agrismart.platform.common.util.TimeFormats.DATE_TIME);
  }
}
