package com.agrismart.platform.alert.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 告警规则新增/编辑请求。
 *
 * <p>新增与编辑共用：conditions 整体覆盖，即先删除旧条件再写入新条件。</p>
 *
 * @param name       规则名称
 * @param level      告警等级 info/serious/urgent
 * @param logic      条件关系 AND/OR
 * @param enabled    是否启用，缺省为启用
 * @param conditions 触发条件，至少一条
 */
public record AlertRuleRequest(
    @NotBlank(message = "规则名称不能为空")
    @Size(max = 100, message = "规则名称不能超过 100 字")
    String name,

    @NotBlank(message = "告警等级不能为空")
    @Pattern(regexp = "info|serious|urgent", message = "告警等级仅支持 info/serious/urgent")
    String level,

    @NotBlank(message = "条件关系不能为空")
    @Pattern(regexp = "AND|OR", message = "条件关系仅支持 AND/OR")
    String logic,

    Boolean enabled,

    @NotEmpty(message = "触发条件不能为空")
    @Valid
    List<RuleCondition> conditions
) {
}
