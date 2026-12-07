package com.agrismart.platform.farm.vo;

/**
 * 农事计划记录。
 *
 * @param id        计划 id
 * @param name      计划名称
 * @param type      计划类型
 * @param parcelId  关联地块 id
 * @param parcel    关联地块名称
 * @param crop      关联作物
 * @param planDate  计划执行日期 yyyy-MM-dd
 * @param ownerId   负责人用户 id
 * @param owner     负责人姓名
 * @param status    pending/doing/done
 * @param material  关联农资
 * @param frequency once/weekly
 * @param remark    备注
 * @param createdAt 创建时间
 */
public record PlanVO(
    long id,
    String name,
    String type,
    Long parcelId,
    String parcel,
    String crop,
    String planDate,
    Long ownerId,
    String owner,
    String status,
    String material,
    String frequency,
    String remark,
    String createdAt
) {
}
