package com.agrismart.platform.alert.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 告警派单请求。
 *
 * @param assigneeId 处理人用户 id
 * @param opinion    派单说明，可为空
 */
public record AlertAssignRequest(
    @NotNull(message = "处理人不能为空")
    Long assigneeId,

    String opinion
) {
}
