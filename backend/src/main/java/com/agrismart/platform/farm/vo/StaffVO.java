package com.agrismart.platform.farm.vo;

import java.math.BigDecimal;

/**
 * 员工档案记录。
 *
 * @param id         员工 id
 * @param no         工号 YG-001
 * @param name       姓名
 * @param post       岗位 农户/工人/技术员
 * @param parkId     所属园区 id
 * @param park       所属园区名称
 * @param phone      手机号
 * @param monthHours 本月工时
 * @param status     active/resigned
 */
public record StaffVO(
    long id,
    String no,
    String name,
    String post,
    Long parkId,
    String park,
    String phone,
    BigDecimal monthHours,
    String status
) {
}
