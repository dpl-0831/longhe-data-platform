package com.agrismart.platform.alert.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 告警规则触发条件。
 *
 * <p>规则新增、编辑与数据层写入共用该结构，避免各层重复定义条件字段。</p>
 *
 * @param metric 监测指标
 * @param op     比较符 >=/<=/>/</
 * @param value  阈值
 * @param unit   单位
 */
public record RuleCondition(
    @NotBlank(message = "监测指标不能为空")
    @Size(max = 30, message = "监测指标不能超过 30 字")
    String metric,

    @NotBlank(message = "比较符不能为空")
    @Pattern(regexp = ">=|<=|>|<", message = "比较符仅支持 >=/<=/>/<")
    String op,

    @NotNull(message = "阈值不能为空")
    Double value,

    @NotBlank(message = "单位不能为空")
    @Size(max = 10, message = "单位不能超过 10 字")
    String unit
) {
}
