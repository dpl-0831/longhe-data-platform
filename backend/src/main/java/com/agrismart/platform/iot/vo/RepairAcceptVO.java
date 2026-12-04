package com.agrismart.platform.iot.vo;

/**
 * 维修工单接单响应。
 *
 * <p>接口设计报告 5.25 约定接单后状态变为 repairing。</p>
 */
public record RepairAcceptVO(long id, String status, String acceptedAt) {
}
