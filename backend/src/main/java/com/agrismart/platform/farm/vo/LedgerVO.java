package com.agrismart.platform.farm.vo;

/**
 * 农事台账记录。
 *
 * <p>由已完成的农事工单与农药使用记录按日期聚合而成，type 区分
 * “农事作业”与“农药使用”，供农事历史台账时间轴展示。</p>
 *
 * @param id       来源记录 id
 * @param type     台账类型
 * @param time     发生时间 yyyy-MM-dd 或 yyyy-MM-dd HH:mm
 * @param parcel   地块名称
 * @param code     流水号（工单编号或农药台账编号）
 * @param content  台账内容
 * @param operator 操作人
 */
public record LedgerVO(
    long id,
    String type,
    String time,
    String parcel,
    String code,
    String content,
    String operator
) {
}
