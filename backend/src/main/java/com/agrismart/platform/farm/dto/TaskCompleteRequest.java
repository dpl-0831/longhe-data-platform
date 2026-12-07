package com.agrismart.platform.farm.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 农事工单完工（打卡）请求。
 *
 * @param clockinTime 打卡时间，支持 yyyy-MM-dd HH:mm:ss / yyyy-MM-dd HH:mm，可为空
 * @param actualDate  实际完成日期，可为空（默认今天）
 * @param remark      完工备注，可为空
 */
public record TaskCompleteRequest(
    String clockinTime,

    LocalDate actualDate,

    @Size(max = 500, message = "备注不能超过500个字符")
    String remark
) {
}
