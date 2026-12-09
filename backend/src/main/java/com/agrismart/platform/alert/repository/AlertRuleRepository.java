package com.agrismart.platform.alert.repository;

import com.agrismart.platform.alert.dto.RuleCondition;
import com.agrismart.platform.alert.vo.AlertRuleVO;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 告警规则数据访问层。
 *
 * <p>对应 alert_rule 与 alert_rule_condition：规则分页查询（附带触发条件）、
 * 新增/编辑（条件整体覆盖）与删除，并提供被告警引用计数供删除前校验。</p>
 */
@Repository
public class AlertRuleRepository {

  private static final RowMapper<AlertRuleVO> RULE_ROW = (resultSet, rowNum) -> new AlertRuleVO(
      resultSet.getLong("id"),
      resultSet.getString("name"),
      resultSet.getString("level"),
      resultSet.getString("logic"),
      resultSet.getBoolean("enabled"),
      List.of()
  );

  private final JdbcTemplate jdbcTemplate;

  public AlertRuleRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 统计规则数量。
   *
   * @param keyword 规则名称关键字，可为空
   * @param enabled 启用开关，可为空
   * @return 总数
   */
  public long count(String keyword, Boolean enabled) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM alert_rule r WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, enabled);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询规则，并按规则补齐触发条件。
   *
   * @param keyword 规则名称关键字，可为空
   * @param enabled 启用开关，可为空
   * @param offset  偏移量
   * @param size    每页条数
   * @return 规则列表
   */
  public List<AlertRuleVO> find(String keyword, Boolean enabled, int offset, int size) {
    StringBuilder sql = new StringBuilder("""
        SELECT r.id, r.name, r.level, r.logic, r.enabled
          FROM alert_rule r
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendFilters(sql, args, keyword, enabled);
    sql.append(" ORDER BY r.id LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    List<AlertRuleVO> rules = jdbcTemplate.query(sql.toString(), RULE_ROW, args.toArray());
    fillConditions(rules);
    return rules;
  }

  /**
   * 按 id 查询规则（含触发条件）。
   *
   * @param id 规则 id
   * @return 规则
   */
  public Optional<AlertRuleVO> findById(long id) {
    List<AlertRuleVO> rows = jdbcTemplate.query("""
        SELECT r.id, r.name, r.level, r.logic, r.enabled
          FROM alert_rule r
         WHERE r.id = ?
        """, RULE_ROW, id);
    if (rows.isEmpty()) {
      return Optional.empty();
    }
    fillConditions(rows);
    return Optional.of(rows.get(0));
  }

  /**
   * 新增规则与触发条件。
   *
   * @param name       规则名称
   * @param level      告警等级
   * @param logic      条件关系
   * @param enabled    是否启用
   * @param conditions 触发条件
   * @return 新规则 id
   */
  public long insert(String name, String level, String logic, boolean enabled,
      List<RuleCondition> conditions) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      var statement = connection.prepareStatement("""
          INSERT INTO alert_rule (tenant_id, name, level, logic, enabled)
          VALUES ('default', ?, ?, ?, ?)
          """, java.sql.Statement.RETURN_GENERATED_KEYS);
      statement.setString(1, name);
      statement.setString(2, level);
      statement.setString(3, logic);
      statement.setBoolean(4, enabled);
      return statement;
    }, keyHolder);
    long ruleId = keyHolder.getKey().longValue();
    replaceConditions(ruleId, conditions);
    return ruleId;
  }

  /**
   * 更新规则并整体覆盖触发条件。
   *
   * @param id         规则 id
   * @param name       规则名称
   * @param level      告警等级
   * @param logic      条件关系
   * @param enabled    是否启用
   * @param conditions 触发条件
   * @return 受影响行数
   */
  public int update(long id, String name, String level, String logic, boolean enabled,
      List<RuleCondition> conditions) {
    int updated = jdbcTemplate.update("""
        UPDATE alert_rule
           SET name = ?, level = ?, logic = ?, enabled = ?
         WHERE id = ?
        """, name, level, logic, enabled, id);
    replaceConditions(id, conditions);
    return updated;
  }

  /**
   * 删除规则及其触发条件。
   *
   * @param id 规则 id
   * @return 受影响行数
   */
  public int delete(long id) {
    jdbcTemplate.update("DELETE FROM alert_rule_condition WHERE rule_id = ?", id);
    return jdbcTemplate.update("DELETE FROM alert_rule WHERE id = ?", id);
  }

  /**
   * 统计引用该规则的告警数量。
   *
   * @param ruleId 规则 id
   * @return 引用数
   */
  public long countAlerts(long ruleId) {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM alert_record WHERE rule_id = ?", Long.class, ruleId);
    return count == null ? 0L : count;
  }

  /**
   * 规则名称是否已被其他规则占用。
   *
   * @param name      规则名称
   * @param excludeId 排除的规则 id，新增时为 null
   * @return 是否存在
   */
  public boolean existsName(String name, Long excludeId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM alert_rule WHERE name = ?");
    List<Object> args = new ArrayList<>();
    args.add(name);
    if (excludeId != null) {
      sql.append(" AND id <> ?");
      args.add(excludeId);
    }
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count != null && count > 0;
  }

  private void replaceConditions(long ruleId, List<RuleCondition> conditions) {
    jdbcTemplate.update("DELETE FROM alert_rule_condition WHERE rule_id = ?", ruleId);
    for (RuleCondition condition : conditions) {
      jdbcTemplate.update("""
          INSERT INTO alert_rule_condition (tenant_id, rule_id, metric, op, value, unit)
          VALUES ('default', ?, ?, ?, ?, ?)
          """, ruleId, condition.metric(), condition.op(), condition.value(), condition.unit());
    }
  }

  private void fillConditions(List<AlertRuleVO> rules) {
    if (rules.isEmpty()) {
      return;
    }
    Map<Long, List<AlertRuleVO.Condition>> grouped = new LinkedHashMap<>();
    List<Long> ids = rules.stream().map(AlertRuleVO::id).toList();
    StringBuilder placeholders = new StringBuilder();
    for (int i = 0; i < ids.size(); i++) {
      placeholders.append(i == 0 ? "?" : ",?");
    }
    jdbcTemplate.query(
        "SELECT id, rule_id, metric, op, value, unit FROM alert_rule_condition"
            + " WHERE rule_id IN (" + placeholders + ") ORDER BY id",
        (resultSet, rowNum) -> {
          long ruleId = resultSet.getLong("rule_id");
          grouped.computeIfAbsent(ruleId, key -> new ArrayList<>()).add(
              new AlertRuleVO.Condition(
                  resultSet.getLong("id"),
                  resultSet.getString("metric"),
                  resultSet.getString("op"),
                  resultSet.getDouble("value"),
                  resultSet.getString("unit")));
          return null;
        },
        ids.toArray());

    List<AlertRuleVO> filled = new ArrayList<>();
    for (AlertRuleVO rule : rules) {
      filled.add(new AlertRuleVO(rule.id(), rule.name(), rule.level(), rule.logic(),
          rule.enabled(), grouped.getOrDefault(rule.id(), List.of())));
    }
    rules.clear();
    rules.addAll(filled);
  }

  private void appendFilters(StringBuilder sql, List<Object> args, String keyword, Boolean enabled) {
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND r.name LIKE ?");
      args.add("%" + keyword.trim() + "%");
    }
    if (enabled != null) {
      sql.append(" AND r.enabled = ?");
      args.add(enabled ? 1 : 0);
    }
  }
}
