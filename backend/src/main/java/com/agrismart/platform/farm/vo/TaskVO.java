package com.agrismart.platform.farm.vo;

/**
 * 农事工单记录。
 *
 * @param id          工单 id
 * @param code        工单编号 GD-yyyyMMdd-NN
 * @param name        工单名称
 * @param parcelId    地块 id
 * @param parcel      地块名称
 * @param parkId      园区 id
 * @param park        园区名称
 * @param workerId    执行人（farm_staff.id）
 * @param worker      执行人姓名
 * @param planDate    计划执行日期 yyyy-MM-dd
 * @param actualDate  实际完成日期 yyyy-MM-dd，未完成为空串
 * @param status      pending/in_progress/done
 * @param clockinTime 打卡时间 yyyy-MM-dd HH:mm:ss，未打卡为空串
 * @param remark      派工备注
 * @param createdAt   创建时间
 */
public record TaskVO(
    long id,
    String code,
    String name,
    Long parcelId,
    String parcel,
    Long parkId,
    String park,
    Long workerId,
    String worker,
    String planDate,
    String actualDate,
    String status,
    String clockinTime,
    String remark,
    String createdAt
) {
}
