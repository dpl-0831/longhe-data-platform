package com.agrismart.platform.trace.vo;

/**
 * 采收批次。
 *
 * <p>对应 trace_batch，列表与详情共用。published 表示是否已生成溯源码，
 * scanCount 为该批次全部溯源码的累计扫码次数之和。</p>
 *
 * @param id          批次 id
 * @param batchNo     批次号
 * @param parcelId    地块 id
 * @param parcel      地块名称
 * @param crop        作物
 * @param harvestDate 采收日期
 * @param yieldAmount 产量 kg
 * @param grade       等级 特级/一级/二级
 * @param labStatus   检测状态 tested/untested
 * @param published   是否已生成溯源码
 * @param scanCount   累计扫码次数
 * @param createdAt   登记时间
 */
public record BatchVO(
    long id,
    String batchNo,
    long parcelId,
    String parcel,
    String crop,
    String harvestDate,
    double yieldAmount,
    String grade,
    String labStatus,
    boolean published,
    int scanCount,
    String createdAt
) {
}
