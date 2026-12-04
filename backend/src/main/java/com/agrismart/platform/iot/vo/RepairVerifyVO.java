package com.agrismart.platform.iot.vo;

/**
 * 维修工单验收响应。
 *
 * <p>对应接口设计报告 5.26：通过为 verified，驳回回到待验收状态。</p>
 */
public record RepairVerifyVO(
    long id,
    String status,
    String verifiedBy,
    String verifiedAt
) {
}
