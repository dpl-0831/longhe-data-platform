package com.agrismart.platform.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 农资出入库登记请求。
 *
 * @param materialId 物料 id
 * @param type       类型 IN 入库 / OUT 出库
 * @param qty        数量
 * @param party      经办人/往来单位，可为空
 * @param occurredAt 发生日期，缺省为当天
 */
public record RecordRequest(
    @NotNull(message = "物料不能为空")
    Long materialId,

    @NotBlank(message = "出入库类型不能为空")
    @Pattern(regexp = "IN|OUT", message = "出入库类型仅支持 IN/OUT")
    String type,

    @NotNull(message = "数量不能为空")
    @DecimalMin(value = "0.0001", message = "数量必须大于 0")
    @Digits(integer = 9, fraction = 0, message = "数量必须为整数")
    Double qty,

    @Size(max = 100, message = "经办人不能超过 100 字")
    String party,

    LocalDate occurredAt
) {
}
