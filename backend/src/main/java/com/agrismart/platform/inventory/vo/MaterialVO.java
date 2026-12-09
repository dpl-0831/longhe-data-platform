package com.agrismart.platform.inventory.vo;

/**
 * 农资物料。
 *
 * <p>对应 inv_material。status 由库存与预警阈值推导：stock 不高于 threshold
 * 时为 low，否则为 normal。</p>
 *
 * @param id        物料 id
 * @param name      物料名称
 * @param category  分类 种子/化肥/农药/地膜
 * @param spec      规格
 * @param unit      单位
 * @param stock     当前库存
 * @param threshold 预警阈值
 * @param status    库存状态 low/normal
 * @param createdAt 入库时间
 */
public record MaterialVO(
    long id,
    String name,
    String category,
    String spec,
    String unit,
    double stock,
    double threshold,
    String status,
    String createdAt
) {
}
