package com.agrismart.platform.trace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 采收批次登记/编辑请求。
 *
 * <p>新增时 batchNo 可为空，服务层按 PC-yyyyMMdd-NNN 规则自动生成；
 * 编辑时批次号不可变更。</p>
 *
 * @param batchNo     批次号，新增时可为空
 * @param parcelId    地块 id
 * @param crop        作物
 * @param harvestDate 采收日期
 * @param yieldAmount 产量 kg
 * @param grade       等级，可为空
 */
public record BatchRequest(
    @Size(max = 30, message = "批次号不能超过 30 字")
    String batchNo,

    @NotNull(message = "地块不能为空")
    Long parcelId,

    @NotBlank(message = "作物不能为空")
    @Size(max = 50, message = "作物不能超过 50 字")
    String crop,

    @NotNull(message = "采收日期不能为空")
    LocalDate harvestDate,

    @NotNull(message = "产量不能为空")
    @Positive(message = "产量必须大于 0")
    Double yieldAmount,

    @Size(max = 20, message = "等级不能超过 20 字")
    String grade
) {
}
