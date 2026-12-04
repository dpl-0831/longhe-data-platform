package com.agrismart.platform.system.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 操作日志数据访问层。
 *
 * <p>对应接口设计报告 5.15：支持按操作人/模块关键字、模块、执行结果与日期
 * 范围分页查询；同时提供系统管理变更操作的审计写入。</p>
 */
@Repository
public class SystemLogRepository {

  private final JdbcTemplate jdbcTemplate;

  public SystemLogRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计操作日志数量。
   *
   * @param keyword   操作人/模块/内容关键字，可为空
   * @param module    操作模块，可为空
   * @param status    执行结果 success/fail，可为空
   * @param startTime 开始时间，可为空
   * @param endTime   结束时间，可为空
   * @return 总数
   */
  public long count(String keyword, String module, String status, LocalDateTime startTime,
      LocalDateTime endTime) {
    StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
          FROM sys_log l
          LEFT JOIN sys_user u ON u.id = l.operator_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, module, status, startTime, endTime);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0 : count;
  }

  /**
   * 分页查询操作日志。
   *
   * @param keyword   关键字，可为空
   * @param module    操作模块，可为空
   * @param status    执行结果，可为空
   * @param startTime 开始时间，可为空
   * @param endTime   结束时间，可为空
   * @param offset    偏移量
   * @param size      每页条数
   * @return 日志行
   */
  public List<LogRow> findPage(String keyword, String module, String status,
      LocalDateTime startTime, LocalDateTime endTime, int offset, int size) {
    StringBuilder sql = new StringBuilder("""
        SELECT l.id, u.name AS operator_name, l.ip, l.module, l.content,
               l.duration_ms, l.status, l.created_at
          FROM sys_log l
          LEFT JOIN sys_user u ON u.id = l.operator_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, module, status, startTime, endTime);
    sql.append(" ORDER BY l.created_at DESC, l.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new LogRow(
        resultSet.getLong("id"),
        resultSet.getString("operator_name"),
        resultSet.getString("ip"),
        resultSet.getString("module"),
        resultSet.getString("content"),
        resultSet.getInt("duration_ms"),
        resultSet.getString("status"),
        resultSet.getTimestamp("created_at").toLocalDateTime()
    ), args.toArray());
  }

  /**
   * 写入审计日志。
   *
   * @param operatorId 操作人 id
   * @param ip         客户端 IP，可为空
   * @param module     操作模块
   * @param content    操作内容
   * @param status     执行结果 success/fail
   * @param durationMs 耗时毫秒
   */
  public void append(long operatorId, String ip, String module, String content, String status,
      int durationMs) {
    jdbcTemplate.update("""
        INSERT INTO sys_log (tenant_id, operator_id, ip, module, content, duration_ms, status)
        VALUES ('default', ?, ?, ?, ?, ?, ?)
        """, operatorId, ip, module, content, durationMs, status);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String keyword, String module,
      String status, LocalDateTime startTime, LocalDateTime endTime) {
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (u.name LIKE ? OR l.module LIKE ? OR l.content LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
      args.add(like);
    }
    if (StringUtils.hasText(module)) {
      sql.append(" AND l.module = ?");
      args.add(module.trim());
    }
    if (StringUtils.hasText(status)) {
      sql.append(" AND l.status = ?");
      args.add(status.trim());
    }
    if (startTime != null) {
      sql.append(" AND l.created_at >= ?");
      args.add(Timestamp.valueOf(startTime));
    }
    if (endTime != null) {
      sql.append(" AND l.created_at < ?");
      args.add(Timestamp.valueOf(endTime));
    }
  }

  /**
   * 操作日志行。
   */
  public record LogRow(
      long id,
      String operatorName,
      String ip,
      String module,
      String content,
      int duration,
      String status,
      LocalDateTime createdAt
  ) {
  }
}
