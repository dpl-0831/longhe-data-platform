package com.agrismart.platform.alert.vo;

import java.util.List;

/**
 * 告警规则及其触发条件。
 *
 * <p>对应 alert_rule 与 alert_rule_condition：条件按 id 升序返回，
 * logic 为 AND/OR，enabled 为启用开关。</p>
 *
 * @param id         规则 id
 * @param name       规则名称
 * @param level      告警等级 info/serious/urgent
 * @param logic      条件关系 AND/OR
 * @param enabled    是否启用
 * @param conditions 触发条件，至少一条
 */
public record AlertRuleVO(
    long id,
    String name,
    String level,
    String logic,
    boolean enabled,
    List<Condition> conditions
) {

  /**
   * 单条触发条件。
   *
   * @param id    条件 id
   * @param metric 监测指标
   * @param op    比较符 >=/<=/>/</
   * @param value 阈值
   * @param unit  单位
   */
  public record Condition(
      long id,
      String metric,
      String op,
      double value,
      String unit
  ) {
  }
}
