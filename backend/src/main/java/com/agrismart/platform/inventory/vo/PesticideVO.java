package com.agrismart.platform.inventory.vo;

/**
 * 农药使用台账。
 *
 * <p>对应 farm_pesticide_usage，记录农药名称、登记证号、地块、用量与安全间隔期，
 * 供农药台账页与安全监管查询。</p>
 *
 * @param id           台账 id
 * @param drugName     农药名称
 * @param regNo        登记证号
 * @param parcelId     地块 id
 * @param parcel       地块名称
 * @param crop         作物
 * @param usedAt       使用日期
 * @param dose         用量
 * @param intervalDays 安全间隔期（天）
 * @param recycled     包装是否回收
 * @param operator     操作人
 */
public record PesticideVO(
    long id,
    String drugName,
    String regNo,
    long parcelId,
    String parcel,
    String crop,
    String usedAt,
    String dose,
    int intervalDays,
    boolean recycled,
    String operator
) {
}
