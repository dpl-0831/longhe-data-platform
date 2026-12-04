package com.agrismart.platform.iot.vo;

/**
 * 维修工单派单响应。
 *
 * <p>对应接口设计报告 5.25。</p>
 */
public record RepairAssignVO(
    long id,
    String code,
    String status,
    String assignee,
    String assignedAt
) {
}
