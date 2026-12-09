package com.agrismart.platform.alert.repository;

import com.agrismart.platform.alert.vo.AlertStatsVO;
import com.agrismart.platform.alert.vo.AlertStepVO;
import com.agrismart.platform.alert.vo.AlertVO;
import com.agrismart.platform.common.util.TimeFormats;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 告警记录数据访问层。
 *
 * <p>对应 alert_record 与 alert_step：分页查询、状态流转写入、处理时间线推进
 * 与统计汇总。列表查询关联设备、地块、规则与认领人，对外字段与告警页面保持一致。</p>
 */
@Repository
public class AlertRepository {

  private static final String SELECT_COLUMNS = """
      SELECT a.id,
             a.code,
             a.level,
             a.type,
             a.title,
             a.content,
             COALESCE(d.name, '') AS device_name,
             COALESCE(p.name, '') AS parcel_name,
             COALESCE(r.name, '') AS rule_name,
             COALESCE(a.abnormal_value, '') AS abnormal_value,
             a.occurred_at,
             a.status,
             a.is_read,
             COALESCE(cu.name, '') AS claim_by_name,
             COALESCE(a.opinion, '') AS opinion,
             COALESCE(a.result, '') AS result_value
        FROM alert_record a
        LEFT JOIN iot_device d ON d.id = a.device_id
        LEFT JOIN farm_parcel p ON p.id = a.parcel_id
        LEFT JOIN alert_rule r ON r.id = a.rule_id
        LEFT JOIN sys_user cu ON cu.id = a.claim_by
      """;

  private static final RowMapper<AlertVO> ALERT_ROW = (resultSet, rowNum) -> new AlertVO(
      resultSet.getLong("id"),
      resultSet.getString("code"),
      resultSet.getString("level"),
      resultSet.getString("type"),
      resultSet.getString("title"),
      resultSet.getString("content"),
      resultSet.getString("device_name"),
      resultSet.getString("parcel_name"),
      TimeFormats.minute(toLocalDateTime(resultSet.getTimestamp("occurred_at"))),
      resultSet.getString("status"),
      resultSet.getBoolean("is_read"),
      resultSet.getString("claim_by_name"),
      resultSet.getString("opinion"),
      resultSet.getString("result_value"),
      resultSet.getString("abnormal_value"),
      resultSet.getString("rule_name"),
      List.of()
  );

  private final JdbcTemplate jdbcTemplate;

  public AlertRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计告警数量。
   *
   * @param level     等级，可为空
   * @param status    状态，可为空
   * @param keyword   编号/标题/描述关键字，可为空
   * @param startDate 发生日期起，可为空
   * @param endDate   发生日期止，可为空
   * @return 总数
   */
  public long count(String level, String status, String keyword, LocalDate startDate,
      LocalDate endDate) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM alert_record a WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, level, status, keyword, startDate, endDate);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询告警。
   *
   * @param level     等级，可为空
   * @param status    状态，可为空
   * @param keyword   关键字，可为空
   * @param startDate 发生日期起，可为空
   * @param endDate   发生日期止，可为空
   * @param offset    偏移量
   * @param size      每页条数
   * @return 告警列表（steps 为空数组）
   */
  public List<AlertVO> find(String level, String status, String keyword, LocalDate startDate,
      LocalDate endDate, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, level, status, keyword, startDate, endDate);
    sql.append(" ORDER BY a.occurred_at DESC, a.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), ALERT_ROW, args.toArray());
  }

  /**
   * 按 id 查询告警（不含时间线）。
   *
   * @param id 告警 id
   * @return 告警记录
   */
  public Optional<AlertVO> findById(long id) {
    List<AlertVO> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE a.id = ?", ALERT_ROW, id);
    return rows.stream().findFirst();
  }

  /**
   * 查询告警处理时间线。
   *
   * @param alertId 告警 id
   * @return 时间线节点，按 id 升序
   */
  public List<AlertStepVO> findSteps(long alertId) {
    return jdbcTemplate.query("""
        SELECT id, text, time, done
          FROM alert_step
         WHERE alert_id = ?
         ORDER BY id
        """, (resultSet, rowNum) -> new AlertStepVO(
        resultSet.getLong("id"),
        resultSet.getString("text"),
        TimeFormats.dateTime(toLocalDateTime(resultSet.getTimestamp("time"))),
        resultSet.getBoolean("done")
    ), alertId);
  }

  /**
   * 告警统计：按状态汇总、按等级汇总与当日新增数。
   *
   * @return 统计结果
   */
  public AlertStatsVO stats() {
    Map<String, Long> byStatus = new LinkedHashMap<>();
    jdbcTemplate.query("SELECT status, COUNT(*) AS cnt FROM alert_record GROUP BY status",
        (RowCallbackHandler) resultSet ->
            byStatus.put(resultSet.getString("status"), resultSet.getLong("cnt")));

    Map<String, Long> byLevel = new LinkedHashMap<>();
    jdbcTemplate.query("SELECT level, COUNT(*) AS cnt FROM alert_record GROUP BY level",
        (RowCallbackHandler) resultSet ->
            byLevel.put(resultSet.getString("level"), resultSet.getLong("cnt")));

    Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM alert_record", Long.class);
    Long today = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM alert_record WHERE DATE(occurred_at) = CURDATE()", Long.class);

    return new AlertStatsVO(
        total == null ? 0L : total,
        byStatus.getOrDefault("unhandled", 0L),
        byStatus.getOrDefault("dispatched", 0L),
        byStatus.getOrDefault("processing", 0L),
        byStatus.getOrDefault("archived", 0L),
        today == null ? 0L : today,
        byLevel);
  }

  /**
   * 标记告警已读。
   *
   * @param id 告警 id
   * @return 受影响行数
   */
  public int markRead(long id) {
    return jdbcTemplate.update(
        "UPDATE alert_record SET is_read = 1 WHERE id = ? AND is_read = 0", id);
  }

  /**
   * 认领告警：写入认领人与认领时间，状态转为处理中。
   *
   * @param id     告警 id
   * @param userId 认领人用户 id
   * @param time   认领时间
   * @return 受影响行数
   */
  public int claim(long id, long userId, LocalDateTime time) {
    return jdbcTemplate.update("""
        UPDATE alert_record
           SET claim_by = ?, claim_time = ?, status = 'processing', is_read = 1
         WHERE id = ?
        """, userId, Timestamp.valueOf(time), id);
  }

  /**
   * 派单告警：写入处理人与派单时间，状态转为已派单。
   *
   * @param id         告警 id
   * @param assigneeId 处理人用户 id
   * @param time       派单时间
   * @return 受影响行数
   */
  public int assign(long id, long assigneeId, LocalDateTime time) {
    return jdbcTemplate.update("""
        UPDATE alert_record
           SET assigned_user_id = ?, assigned_at = ?, status = 'dispatched', is_read = 1
         WHERE id = ?
        """, assigneeId, Timestamp.valueOf(time), id);
  }

  /**
   * 处理告警：写入处理意见与结果，状态转为处理中。
   *
   * @param id     告警 id
   * @param opinion 处理意见
   * @param result  处理结果
   * @return 受影响行数
   */
  public int handle(long id, String opinion, String result) {
    return jdbcTemplate.update("""
        UPDATE alert_record
           SET opinion = ?, result = ?, status = 'processing', is_read = 1
         WHERE id = ?
        """, opinion, result, id);
  }

  /**
   * 归档告警：写入处理结果，状态转为已归档。
   *
   * @param id     告警 id
   * @param result 处理结果
   * @return 受影响行数
   */
  public int archive(long id, String result) {
    return jdbcTemplate.update("""
        UPDATE alert_record
           SET result = ?, status = 'archived', is_read = 1
         WHERE id = ?
        """, result, id);
  }

  /**
   * 追加处理时间线节点。
   *
   * @param alertId 告警 id
   * @param text    节点文案
   * @param time    发生时间，可为空（待办节点）
   * @param done    是否已完成
   */
  public void appendStep(long alertId, String text, LocalDateTime time, boolean done) {
    jdbcTemplate.update("""
        INSERT INTO alert_step (tenant_id, alert_id, text, time, done)
        VALUES ('default', ?, ?, ?, ?)
        """, alertId, text, time == null ? null : Timestamp.valueOf(time), done);
  }

  /**
   * 推进时间线：若末节点为待办则改写为完成，否则追加新节点。
   *
   * <p>与告警页面的流转口径一致，保证认领、派单、处理、归档后时间线连贯。</p>
   *
   * @param alertId 告警 id
   * @param text    节点文案
   * @param time    发生时间
   */
  public void advanceStep(long alertId, String text, LocalDateTime time) {
    List<Long> pending = jdbcTemplate.queryForList(
        "SELECT id FROM alert_step WHERE alert_id = ? AND done = 0 ORDER BY id DESC LIMIT 1",
        Long.class, alertId);
    if (pending.isEmpty()) {
      appendStep(alertId, text, time, true);
      return;
    }
    jdbcTemplate.update("UPDATE alert_step SET text = ?, time = ?, done = 1 WHERE id = ?",
        text, Timestamp.valueOf(time), pending.get(0));
  }

  /**
   * 查询用户姓名（派单与时间线文案使用）。
   *
   * @param userId 用户 id
   * @return 用户姓名，不存在时为空
   */
  public Optional<String> findUserName(long userId) {
    List<String> names = jdbcTemplate.queryForList(
        "SELECT name FROM sys_user WHERE id = ?", String.class, userId);
    return names.stream().findFirst();
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String level, String status,
      String keyword, LocalDate startDate, LocalDate endDate) {
    if (StringUtils.hasText(level)) {
      sql.append(" AND a.level = ?");
      args.add(level.trim());
    }
    if (StringUtils.hasText(status)) {
      sql.append(" AND a.status = ?");
      args.add(status.trim());
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (a.code LIKE ? OR a.title LIKE ? OR a.content LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
      args.add(like);
    }
    if (startDate != null) {
      sql.append(" AND DATE(a.occurred_at) >= ?");
      args.add(startDate.toString());
    }
    if (endDate != null) {
      sql.append(" AND DATE(a.occurred_at) <= ?");
      args.add(endDate.toString());
    }
  }

  private static LocalDateTime toLocalDateTime(Timestamp value) {
    return value == null ? null : value.toLocalDateTime();
  }
}
