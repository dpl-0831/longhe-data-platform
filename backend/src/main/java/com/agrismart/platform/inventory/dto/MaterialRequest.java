package com.agrismart.platform.inventory.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 农资物料新增/编辑请求。
 *
 * @param name      物料名称
 * @param category  分类
 * @param spec      规格，可为空
 * @param unit      单位
 * @param stock     当前库存，新增时可为空（缺省为 0）
 * @param threshold 预警阈值
 */
public record MaterialRequest(
    @NotBlank(message = "物料名称不能为空")
    @Size(max = 100, message = "物料名称不能超过 100 字")
    String name,

    @NotBlank(message = "分类不能为空")
    @Pattern(regexp = "种子|化肥|农药|地膜", message = "分类仅支持 种子/化肥/农药/地膜")
    String category,

    @Size(max = 100, message = "规格不能超过 100 字")
    String spec,

    @NotBlank(message = "单位不能为空")
    @Size(max = 20, message = "单位不能超过 20 字")
    String unit,

    @DecimalMin(value = "0", message = "库存不能为负数")
    Double stock,

    @NotNull(message = "预警阈值不能为空")
    @DecimalMin(value = "0", message = "预警阈值不能为负数")
    Double threshold
) {
}
