package com.agrismart.platform.farm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 农事计划新增/编辑请求。
 *
 * <p>type 仅支持 播种/施肥/打药/除草/采收；status 为空时新增默认 pending，
 * frequency 支持 once/weekly（兼容前端“单次/每周”文案）。</p>
 *
 * @param name      计划名称
 * @param type      计划类型
 * @param parcelId  关联地块 id
 * @param crop      关联作物
 * @param planDate  计划执行日期
 * @param ownerId   负责人用户 id
 * @param status    pending/doing/done
 * @param material  关联农资
 * @param frequency once/weekly
 * @param remark    备注
 */
public record PlanRequest(
    @NotBlank(message = "计划名称不能为空")
    @Size(max = 100, message = "计划名称不能超过100个字符")
    String name,

    @NotBlank(message = "计划类型不能为空")
    String type,

    @NotNull(message = "关联地块不能为空")
    Long parcelId,

    @Size(max = 50, message = "作物名称不能超过50个字符")
    String crop,

    @NotNull(message = "计划日期不能为空")
    LocalDate planDate,

    Long ownerId,

    String status,

    @Size(max = 100, message = "关联农资不能超过100个字符")
    String material,

    String frequency,

    @Size(max = 500, message = "备注不能超过500个字符")
    String remark
) {
}
