package com.agrismart.platform.iot.repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 维修工单数据访问层。
 *
 * <p>对应接口设计报告 5.12、5.24、5.25、5.26。数据库状态值为
 * pending/assigned/repairing/verifying/done，接口层再映射为报告约定的
 * pending/assigned/repairing/completed/verified。</p>
 */
@Repository
public class IotRepairRepository {

  private static final String SELECT_COLUMNS = """
      SELECT r.id,
             r.code,
             d.code AS device_code,
             d.name AS device_name,
             r.fault_desc,
             r.level,
             r.status,
             r.created_at,
             ru.name AS reporter_name,
             au.name AS assignee_name,
             r.assignee_id,
             r.accepted_at,
             r.fault_reason,
             r.repair_desc,
             r.parts_used,
             r.labor_hours,
             r.photos,
             r.result,
             r.finished_at,
             r.verify_at
        FROM iot_repair_order r
        JOIN iot_device d ON d.id = r.device_id
        LEFT JOIN sys_user ru ON ru.id = r.reporter_id
        LEFT JOIN sys_user au ON au.id = r.assignee_id
      """;

  private final JdbcTemplate jdbcTemplate;

  public IotRepairRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计维修工单数量。
   *
   * @param statuses 数据库状态集合，空表示不限
   * @param keyword  工单号或设备名称关键字
   * @param level    紧急程度 normal/urgent，可为空
   * @return 总数
   */
  public long count(List<String> statuses, String keyword, String level) {
    StringBuilder sql = new StringBuilder("""
        SELECT COUNT(*)
          FROM iot_repair_order r
          JOIN iot_device d ON d.id = r.device_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, statuses, keyword, level);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0 : count;
  }

  /**
   * 分页查询维修工单。
   *
   * @param statuses 数据库状态集合，空表示不限
   * @param keyword  工单号或设备名称关键字
   * @param level    紧急程度 normal/urgent，可为空
   * @param offset   偏移量
   * @param size     每页条数
   * @return 工单行
   */
  public List<RepairRow> findPage(List<String> statuses, String keyword, String level,
      int offset, int size) {
    StringBuilder sql = new StringBuilder(SELECT_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, statuses, keyword, level);
    sql.append(" ORDER BY r.created_at DESC, r.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> mapRow(resultSet),
        args.toArray());
  }

  /**
   * 按主键查询维修工单。
   *
   * @param id 工单主键
   * @return 工单行
   */
  public Optional<RepairRow> findById(long id) {
    List<RepairRow> rows = jdbcTemplate.query(SELECT_COLUMNS + " WHERE r.id = ?",
        (resultSet, rowNum) -> mapRow(resultSet), id);
    return rows.stream().findFirst();
  }

  /**
   * 按姓名或账号查询可派单用户（仅启用账号）。
   *
   * @param name 姓名或账号
   * @return 用户
   */
  public Optional<UserRow> findUserByNameOrUsername(String name) {
    List<UserRow> rows = jdbcTemplate.query("""
        SELECT id, name
          FROM sys_user
         WHERE (name = ? OR username = ?)
           AND enabled = 1
         LIMIT 1
        """, (resultSet, rowNum) -> new UserRow(
        resultSet.getLong("id"),
        resultSet.getString("name")
    ), name, name);
    return rows.stream().findFirst();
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
   * 派单。
   *
   * @param id         工单 id
   * @param assigneeId 维修人 id
   * @param assignedAt 派单时间
   * @return 受影响行数
   */
  public int assign(long id, long assigneeId, LocalDateTime assignedAt) {
    return jdbcTemplate.update("""
        UPDATE iot_repair_order
           SET status = 'assigned', assignee_id = ?, assigned_at = ?
         WHERE id = ?
        """, assigneeId, Timestamp.valueOf(assignedAt), id);
  }

  /**
   * 接单。
   *
   * @param id         工单 id
   * @param acceptedAt 接单时间
   * @return 受影响行数
   */
  public int accept(long id, LocalDateTime acceptedAt) {
    return jdbcTemplate.update("""
        UPDATE iot_repair_order
           SET status = 'repairing', accepted_at = ?
         WHERE id = ?
        """, Timestamp.valueOf(acceptedAt), id);
  }

  /**
   * 提交完工。
   *
   * @param id         工单 id
   * @param faultReason 故障原因
   * @param repairDesc 处理过程
   * @param partsJson  更换配件 JSON
   * @param hours      维修工时
   * @param photosJson 完工照片 JSON
   * @param finishedAt 完工时间
   * @return 受影响行数
   */
  public int complete(long id, String faultReason, String repairDesc, String partsJson,
      Double hours, String photosJson, LocalDateTime finishedAt) {
    return jdbcTemplate.update("""
        UPDATE iot_repair_order
           SET status = 'verifying',
               fault_reason = ?,
               repair_desc = ?,
               parts_used = ?,
               labor_hours = ?,
               photos = ?,
               finished_at = ?
         WHERE id = ?
        """, faultReason, repairDesc, partsJson, hours, photosJson,
        Timestamp.valueOf(finishedAt), id);
  }

  /**
   * 验收通过。
   *
   * @param id         工单 id
   * @param verifyBy   验收人 id
   * @param opinion    验收意见
   * @param verifiedAt 验收时间
   * @return 受影响行数
   */
  public int verifyPass(long id, long verifyBy, String opinion, LocalDateTime verifiedAt) {
    return jdbcTemplate.update("""
        UPDATE iot_repair_order
           SET status = 'done', verify_by = ?, verify_at = ?, verify_opinion = ?
         WHERE id = ?
        """, verifyBy, Timestamp.valueOf(verifiedAt), opinion, id);
  }

  /**
   * 验收驳回，回到待验收状态。
   *
   * @param id         工单 id
   * @param verifyBy   验收人 id
   * @param opinion    驳回原因
   * @param verifiedAt 验收时间
   * @return 受影响行数
   */
  public int verifyReject(long id, long verifyBy, String opinion, LocalDateTime verifiedAt) {
    return jdbcTemplate.update("""
        UPDATE iot_repair_order
           SET status = 'verifying', verify_by = ?, verify_at = ?, verify_opinion = ?
         WHERE id = ?
        """, verifyBy, Timestamp.valueOf(verifiedAt), opinion, id);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, List<String> statuses,
      String keyword, String level) {
    if (statuses != null && !statuses.isEmpty()) {
      sql.append(" AND r.status IN (");
      sql.append("?,".repeat(statuses.size()));
      sql.setLength(sql.length() - 1);
      sql.append(")");
      args.addAll(statuses);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (r.code LIKE ? OR d.name LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    if (StringUtils.hasText(level)) {
      sql.append(" AND r.level = ?");
      args.add(level.trim());
    }
  }

  private RepairRow mapRow(java.sql.ResultSet resultSet) throws java.sql.SQLException {
    Timestamp acceptedAt = resultSet.getTimestamp("accepted_at");
    Timestamp finishedAt = resultSet.getTimestamp("finished_at");
    Timestamp verifyAt = resultSet.getTimestamp("verify_at");
    return new RepairRow(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        resultSet.getString("device_code"),
        resultSet.getString("device_name"),
        resultSet.getString("fault_desc"),
        resultSet.getString("level"),
        resultSet.getString("status"),
        resultSet.getTimestamp("created_at").toLocalDateTime(),
        resultSet.getString("reporter_name"),
        resultSet.getString("assignee_name"),
        resultSet.getObject("assignee_id", Long.class),
        acceptedAt == null ? null : acceptedAt.toLocalDateTime(),
        resultSet.getString("fault_reason"),
        resultSet.getString("repair_desc"),
        resultSet.getString("parts_used"),
        resultSet.getObject("labor_hours", Double.class),
        resultSet.getString("photos"),
        resultSet.getString("result"),
        finishedAt == null ? null : finishedAt.toLocalDateTime(),
        verifyAt == null ? null : verifyAt.toLocalDateTime()
    );
  }

  /**
   * 维修工单行。
   */
  public record RepairRow(
      long id,
      String code,
      String deviceCode,
      String deviceName,
      String faultDesc,
      String level,
      String status,
      LocalDateTime createdAt,
      String reporterName,
      String assigneeName,
      Long assigneeId,
      LocalDateTime acceptedAt,
      String faultReason,
      String repairDesc,
      String partsUsed,
      Double laborHours,
      String photos,
      String result,
      LocalDateTime finishedAt,
      LocalDateTime verifyAt
  ) {
  }

  /**
   * 用户行。
   */
  public record UserRow(long id, String name) {
  }
}
