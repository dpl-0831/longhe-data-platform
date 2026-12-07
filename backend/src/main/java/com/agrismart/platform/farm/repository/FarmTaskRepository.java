package com.agrismart.platform.farm.repository;

import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.farm.vo.LedgerVO;
import com.agrismart.platform.farm.vo.TaskVO;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 农事工单数据访问层。
 *
 * <p>对应数据库 farm_task：分页查询、派工、完工与工单编号生成；同时提供台账
 * 聚合查询，将已完成工单与农药使用记录按日期合并，供农事历史台账展示。</p>
 */
@Repository
public class FarmTaskRepository {

  private static final String SELECT_COLUMNS = """
      SELECT t.id,
             t.code,
             t.name,
             t.parcel_id,
             p.name AS parcel_name,
             t.park_id,
             k.name AS park_name,
             t.worker_id,
             s.name AS worker_name,
             t.plan_date,
             t.actual_date,
             t.status,
             t.clockin_time,
             t.remark,
             t.created_at
        FROM farm_task t
        LEFT JOIN farm_parcel p ON p.id = t.parcel_id
        LEFT JOIN farm_park k ON k.id = t.park_id
        LEFT JOIN farm_staff s ON s.id = t.worker_id
      """;

  private static final String LEDGER_SOURCE = """
      SELECT 'work' AS source,
             t.id AS id,
             t.parcel_id AS parcel_id,
             t.code AS code,
             DATE_FORMAT(COALESCE(t.actual_date, t.plan_date), '%Y-%m-%d') AS work_date,
             COALESCE(DATE_FORMAT(t.clockin_time, '%Y-%m-%d %H:%i'),
                      DATE_FORMAT(COALESCE(t.actual_date, t.plan_date), '%Y-%m-%d')) AS event_time,
             COALESCE(p.name, '') AS parcel_name,
             '农事作业' AS type,
             CONCAT(t.name,
                    IF(t.remark IS NULL OR t.remark = '', '', CONCAT('：', t.remark))) AS content,
             COALESCE(s.name, '') AS operator
        FROM farm_task t
        LEFT JOIN farm_parcel p ON p.id = t.parcel_id
        LEFT JOIN farm_staff s ON s.id = t.worker_id
       WHERE t.status = 'done'
      UNION ALL
      SELECT 'pesticide' AS source,
             u.id AS id,
             u.parcel_id AS parcel_id,
             CONCAT('PEST-', LPAD(u.id, 4, '0')) AS code,
             DATE_FORMAT(u.used_at, '%Y-%m-%d') AS work_date,
             DATE_FORMAT(u.used_at, '%Y-%m-%d') AS event_time,
             COALESCE(p2.name, '') AS parcel_name,
             '农药使用' AS type,
             CONCAT(u.drug_name,
                    IF(u.dose IS NULL OR u.dose = '', '', CONCAT('，用量 ', u.dose)),
                    IF(u.interval_days IS NULL, '', CONCAT('，安全间隔期 ', u.interval_days, ' 天')))
                    AS content,
             COALESCE(su.name, '') AS operator
        FROM farm_pesticide_usage u
        LEFT JOIN farm_parcel p2 ON p2.id = u.parcel_id
        LEFT JOIN sys_user su ON su.id = u.operator_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public FarmTaskRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计工单数量。
   *
   * @param status   状态，可为空
   * @param keyword  工单编号/名称关键字，可为空
   * @param workerId 执行人员工 id，可为空
   * @return 总数
   */
  public long count(String status, String keyword, Long workerId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM farm_task t WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword, workerId);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询工单。
   *
   * @param status   状态，可为空
   * @param keyword  关键字，可为空
   * @param workerId 执行人员工 id，可为空
   * @param offset   偏移量
   * @param size     每页条数
   * @return 工单记录
   */
  public List<TaskVO> find(String status, String keyword, Long workerId, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, status, keyword, workerId);
    sql.append(" ORDER BY t.plan_date DESC, t.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> mapTask(resultSet), args.toArray());
  }

  /**
   * 按 id 查询工单。
   *
   * @param id 工单 id
   * @return 工单记录
   */
  public Optional<TaskVO> findById(long id) {
    List<TaskVO> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE t.id = ?",
        (resultSet, rowNum) -> mapTask(resultSet), id);
    return rows.stream().findFirst();
  }

  /**
   * 按编号查询工单。
   *
   * @param code 工单编号
   * @return 工单记录
   */
  public Optional<TaskVO> findByCode(String code) {
    List<TaskVO> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE t.code = ?",
        (resultSet, rowNum) -> mapTask(resultSet), code);
    return rows.stream().findFirst();
  }

  /**
   * 生成当日工单编号（GD-yyyyMMdd-NN）。
   *
   * @return 工单编号
   */
  public String nextCode() {
    String prefix = "GD-" + LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
    Long max = jdbcTemplate.queryForObject("""
        SELECT COALESCE(MAX(CAST(SUBSTRING(code, 13) AS UNSIGNED)), 0)
          FROM farm_task
         WHERE code LIKE ?
        """, Long.class, prefix + "-%");
    long next = (max == null ? 0L : max) + 1;
    return String.format("%s-%02d", prefix, next);
  }

  /**
   * 新增工单。
   *
   * @param code     工单编号
   * @param name     工单名称
   * @param parcelId 地块 id
   * @param parkId   园区 id
   * @param workerId 执行人员工 id，可为空
   * @param planDate 计划日期
   * @param status   状态
   * @param remark   派工备注
   */
  public void insert(String code, String name, long parcelId, long parkId, Long workerId,
      LocalDate planDate, String status, String remark) {
    jdbcTemplate.update("""
        INSERT INTO farm_task
            (tenant_id, code, name, parcel_id, park_id, worker_id, plan_date, status, remark)
        VALUES ('default', ?, ?, ?, ?, ?, ?, ?, ?)
        """, code, name, parcelId, parkId, workerId, Date.valueOf(planDate), status, remark);
  }

  /**
   * 派工/改派：更新执行人、计划日期与备注。
   *
   * @param id       工单 id
   * @param workerId 执行人员工 id
   * @param planDate 计划日期
   * @param remark   派工备注
   * @return 受影响行数
   */
  public int assign(long id, long workerId, LocalDate planDate, String remark) {
    return jdbcTemplate.update("""
        UPDATE farm_task
           SET worker_id = ?, plan_date = ?, remark = ?
         WHERE id = ?
        """, workerId, Date.valueOf(planDate), remark, id);
  }

  /**
   * 完工：写入实际完成日期、打卡时间与状态。
   *
   * @param id          工单 id
   * @param actualDate  实际完成日期
   * @param clockinTime 打卡时间
   * @param remark      完工备注
   * @return 受影响行数
   */
  public int complete(long id, LocalDate actualDate, LocalDateTime clockinTime, String remark) {
    return jdbcTemplate.update("""
        UPDATE farm_task
           SET actual_date = ?, status = 'done', clockin_time = ?, remark = ?
         WHERE id = ?
        """, Date.valueOf(actualDate), Timestamp.valueOf(clockinTime), remark, id);
  }

  /**
   * 统计台账记录数。
   *
   * @param parcelId  地块 id，可为空
   * @param keyword   流水号/地块/内容/操作人关键字，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 总数
   */
  public long countLedger(Long parcelId, String keyword, LocalDate startDate, LocalDate endDate) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM (").append(LEDGER_SOURCE)
        .append(") l WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendLedgerFilters(sql, args, parcelId, keyword, startDate, endDate);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询台账（已完成工单 + 农药使用记录）。
   *
   * @param parcelId  地块 id，可为空
   * @param keyword   关键字，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @param offset    偏移量
   * @param size      每页条数
   * @return 台账记录
   */
  public List<LedgerVO> findLedger(Long parcelId, String keyword, LocalDate startDate,
      LocalDate endDate, int offset, int size) {
    StringBuilder sql = new StringBuilder("SELECT l.id, l.type, l.event_time, l.parcel_name, ")
        .append("l.code, l.content, l.operator FROM (").append(LEDGER_SOURCE)
        .append(") l WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendLedgerFilters(sql, args, parcelId, keyword, startDate, endDate);
    sql.append(" ORDER BY l.work_date DESC, l.event_time DESC, l.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new LedgerVO(
        resultSet.getLong("id"),
        resultSet.getString("type"),
        resultSet.getString("event_time"),
        resultSet.getString("parcel_name"),
        resultSet.getString("code"),
        resultSet.getString("content"),
        resultSet.getString("operator")
    ), args.toArray());
  }

  private TaskVO mapTask(java.sql.ResultSet resultSet) throws java.sql.SQLException {
    return new TaskVO(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        resultSet.getString("name"),
        resultSet.getObject("parcel_id", Long.class),
        resultSet.getString("parcel_name"),
        resultSet.getObject("park_id", Long.class),
        resultSet.getString("park_name"),
        resultSet.getObject("worker_id", Long.class),
        resultSet.getString("worker_name"),
        toDateString(resultSet.getObject("plan_date", LocalDate.class)),
        toDateString(resultSet.getObject("actual_date", LocalDate.class)),
        resultSet.getString("status"),
        toDateTimeString(resultSet.getTimestamp("clockin_time")),
        resultSet.getString("remark"),
        toDateTimeString(resultSet.getTimestamp("created_at"))
    );
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String status, String keyword,
      Long workerId) {
    if (StringUtils.hasText(status)) {
      sql.append(" AND t.status = ?");
      args.add(status.trim());
    }
    if (workerId != null) {
      sql.append(" AND t.worker_id = ?");
      args.add(workerId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (t.code LIKE ? OR t.name LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
  }

  private void appendLedgerFilters(StringBuilder sql, List<Object> args, Long parcelId,
      String keyword, LocalDate startDate, LocalDate endDate) {
    if (parcelId != null) {
      sql.append(" AND l.parcel_id = ?");
      args.add(parcelId);
    }
    if (startDate != null) {
      sql.append(" AND l.work_date >= ?");
      args.add(startDate.toString());
    }
    if (endDate != null) {
      sql.append(" AND l.work_date <= ?");
      args.add(endDate.toString());
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (l.code LIKE ? OR l.parcel_name LIKE ? OR l.content LIKE ?")
          .append(" OR l.operator LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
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
    return time.format(TimeFormats.DATE_TIME);
  }
}
