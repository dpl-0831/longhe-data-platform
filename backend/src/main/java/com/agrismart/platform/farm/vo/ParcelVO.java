package com.agrismart.platform.farm.vo;

import java.math.BigDecimal;

/**
 * 地块记录。
 *
 * <p>对应数据库 farm_parcel，园区与负责人名称由关联表补全；
 * periodEnd 为空表示长期或未设置，统一返回空串便于前端直接展示。</p>
 *
 * @param id          地块 id
 * @param code        地块编号 DK-001
 * @param name        地块名称
 * @param parkId      所属园区 id
 * @param park        所属园区名称
 * @param location    位置描述
 * @param area        面积（亩）
 * @param soil        土壤类型
 * @param crop        当前作物
 * @param periodStart 周期开始日期 yyyy-MM-dd
 * @param periodEnd   周期结束日期 yyyy-MM-dd，空串表示长期
 * @param status      planting/fallow/idle
 * @param ownerId     负责人用户 id
 * @param owner       负责人姓名
 * @param remark      备注
 */
public record ParcelVO(
    long id,
    String code,
    String name,
    Long parkId,
    String park,
    String location,
    BigDecimal area,
    String soil,
    String crop,
    String periodStart,
    String periodEnd,
    String status,
    Long ownerId,
    String owner,
    String remark
) {
}
