package com.agrismart.platform.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 维修工单派单请求。
 *
 * <p>对应接口设计报告 5.25：assignee 为维修人姓名或登录账号。</p>
 */
public record RepairAssignRequest(
    @NotBlank(message = "维修人不能为空")
    @Size(max = 50, message = "维修人姓名不能超过50个字符")
    String assignee,

    @Size(max = 200, message = "派单备注不能超过200个字符")
    String remark
) {
}
