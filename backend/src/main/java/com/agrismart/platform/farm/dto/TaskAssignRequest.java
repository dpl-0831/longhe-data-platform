package com.agrismart.platform.farm.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 农事工单派发/改派请求。
 *
 * @param workerId 执行人（farm_staff.id）
 * @param planDate 调整后的计划执行日期，可为空
 * @param remark   派工备注，可为空
 */
public record TaskAssignRequest(
    @NotNull(message = "执行人不能为空")
    Long workerId,

    LocalDate planDate,

    @Size(max = 500, message = "备注不能超过500个字符")
    String remark
) {
}
