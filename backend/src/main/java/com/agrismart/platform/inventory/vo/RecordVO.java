package com.agrismart.platform.inventory.vo;

/**
 * 农资出入库记录。
 *
 * <p>对应 inv_record。type 为 IN（入库）或 OUT（出库）。</p>
 *
 * @param id         记录 id
 * @param materialId 物料 id
 * @param material   物料名称
 * @param type       类型 IN/OUT
 * @param qty        数量
 * @param party      经办人/往来单位
 * @param occurredAt 发生时间
 */
public record RecordVO(
    long id,
    long materialId,
    String material,
    String type,
    double qty,
    String party,
    String occurredAt
) {
}
