package com.agrismart.platform.farm.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 地块新增/编辑请求。
 *
 * <p>code 为空时由服务端按 DK-xxx 规则生成；status 为空时默认 planting。
 * 种植周期使用 yyyy-MM-dd 字符串，空串表示长期或未设置。</p>
 *
 * @param code        地块编号，可为空
 * @param name        地块名称
 * @param parkId      所属园区 id
 * @param location    位置描述
 * @param area        面积（亩）
 * @param soil        土壤类型
 * @param crop        当前作物
 * @param periodStart 周期开始日期
 * @param periodEnd   周期结束日期
 * @param status      planting/fallow/idle
 * @param ownerId     负责人用户 id
 * @param remark      备注
 */
public record ParcelRequest(
    @Size(max = 20, message = "地块编号不能超过20个字符")
    String code,

    @NotBlank(message = "地块名称不能为空")
    @Size(max = 100, message = "地块名称不能超过100个字符")
    String name,

    @NotNull(message = "所属园区不能为空")
    Long parkId,

    @Size(max = 200, message = "位置描述不能超过200个字符")
    String location,

    @NotNull(message = "面积不能为空")
    @DecimalMin(value = "0.01", message = "面积必须大于0")
    BigDecimal area,

    @Size(max = 20, message = "土壤类型不能超过20个字符")
    String soil,

    @Size(max = 50, message = "作物名称不能超过50个字符")
    String crop,

    String periodStart,

    String periodEnd,

    String status,

    Long ownerId,

    @Size(max = 500, message = "备注不能超过500个字符")
    String remark
) {
}
