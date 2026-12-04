package com.agrismart.platform.iot.repository;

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
 * 设备控制指令数据访问层。
 *
 * <p>对应接口设计报告 5.2、5.30：指令下发记录与分页查询。接口执行结果
 * 成功/失败/超时分别对应数据库状态 acked/failed/pending、sent。</p>
 */
@Repository
public class IotCommandRepository {

  private static final String SELECT_COLUMNS = """
      SELECT c.id,
             d.code AS device_code,
             d.name AS device_name,
             c.command,
             c.params,
             c.status,
             u.name AS operator_name,
             c.created_at
        FROM iot_command c
        JOIN iot_device d ON d.id = c.device_id
        LEFT JOIN sys_user u ON u.id = c.operator_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public IotCommandRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计指令数量。
   *
   * @param deviceCode 设备编号，可为空
   * @param statuses   数据库状态集合，空表示不限
   * @param keyword    指令编号或设备名称关键字，可为空
   * @param startDate  开始日期，可为空
   * @param endDate    结束日期，可为空
   * @return 总数
   */
  public long count(String deviceCode, List<String> statuses, String keyword,
      LocalDateTime startDate, LocalDateTime endDate) {
    StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
          FROM iot_command c
          JOIN iot_device d ON d.id = c.device_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, deviceCode, statuses, keyword, startDate, endDate);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0 : count;
  }

  /**
   * 分页查询指令。
   *
   * @param deviceCode 设备编号，可为空
   * @param statuses   数据库状态集合，空表示不限
   * @param keyword    关键字，可为空
   * @param startDate  开始日期，可为空
   * @param endDate    结束日期，可为空
   * @param offset     偏移量
   * @param size       每页条数
   * @return 指令行
   */
  public List<CommandRow> findPage(String deviceCode, List<String> statuses, String keyword,
      LocalDateTime startDate, LocalDateTime endDate, int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, deviceCode, statuses, keyword, startDate, endDate);
    sql.append(" ORDER BY c.created_at DESC, c.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new CommandRow(
        resultSet.getLong("id"),
        resultSet.getString("device_code"),
        resultSet.getString("device_name"),
        resultSet.getString("command"),
        resultSet.getString("params"),
        resultSet.getString("status"),
        resultSet.getString("operator_name"),
        resultSet.getTimestamp("created_at").toLocalDateTime()
    ), args.toArray());
  }

  /**
   * 查询用户姓名。
   *
   * @param userId 用户 id
   * @return 姓名，不存在时为空
   */
  public Optional<String> findUserName(long userId) {
    List<String> rows = jdbcTemplate.query("SELECT name FROM sys_user WHERE id = ?",
        (resultSet, rowNum) -> resultSet.getString("name"), userId);
    return rows.stream().findFirst();
  }

  /**
   * 按幂等号查询指令。
   *
   * @param requestId 幂等号
   * @return 指令行
   */
  public Optional<CommandRow> findByRequestId(String requestId) {
    List<CommandRow> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE c.request_id = ?",
        (resultSet, rowNum) -> new CommandRow(
            resultSet.getLong("id"),
            resultSet.getString("device_code"),
            resultSet.getString("device_name"),
            resultSet.getString("command"),
            resultSet.getString("params"),
            resultSet.getString("status"),
            resultSet.getString("operator_name"),
            resultSet.getTimestamp("created_at").toLocalDateTime()
        ), requestId);
    return rows.stream().findFirst();
  }

  /**
   * 新增指令记录。
   *
   * @param deviceId   设备主键
   * @param command    指令
   * @param paramsJson 参数 JSON
   * @param status     状态
   * @param operatorId 操作人 id
   * @param requestId  幂等号，可为空
   * @param createdAt  创建时间
   * @param sentAt     下发时间
   * @param ackedAt    应答时间
   * @return 指令主键
   */
  public long insert(long deviceId, String command, String paramsJson, String status,
      long operatorId, String requestId, LocalDateTime createdAt, LocalDateTime sentAt,
      LocalDateTime ackedAt) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement statement = connection.prepareStatement("""
          INSERT INTO iot_command
              (tenant_id, device_id, command, params, status, operator_id,
               request_id, created_at, sent_at, acked_at)
          VALUES ('default', ?, ?, ?, ?, ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      statement.setLong(1, deviceId);
      statement.setString(2, command);
      statement.setString(3, paramsJson);
      statement.setString(4, status);
      statement.setLong(5, operatorId);
      statement.setString(6, requestId);
      statement.setTimestamp(7, Timestamp.valueOf(createdAt));
      statement.setTimestamp(8, sentAt == null ? null : Timestamp.valueOf(sentAt));
      statement.setTimestamp(9, ackedAt == null ? null : Timestamp.valueOf(ackedAt));
      return statement;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String deviceCode,
      List<String> statuses, String keyword, LocalDateTime startDate, LocalDateTime endDate) {
    if (StringUtils.hasText(deviceCode)) {
      sql.append(" AND d.code = ?");
      args.add(deviceCode.trim());
    }
    if (statuses != null && !statuses.isEmpty()) {
      sql.append(" AND c.status IN (");
      sql.append("?,".repeat(statuses.size()));
      sql.setLength(sql.length() - 1);
      sql.append(")");
      args.addAll(statuses);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (d.name LIKE ? OR d.code LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    if (startDate != null) {
      sql.append(" AND c.created_at >= ?");
      args.add(Timestamp.valueOf(startDate));
    }
    if (endDate != null) {
      sql.append(" AND c.created_at < ?");
      args.add(Timestamp.valueOf(endDate));
    }
  }

  /**
   * 指令行。
   */
  public record CommandRow(
      long id,
      String deviceCode,
      String deviceName,
      String command,
      String params,
      String status,
      String operatorName,
      LocalDateTime createdAt
  ) {
  }
}
