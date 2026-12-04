package com.agrismart.platform.iot.vo;

/**
 * 维修工单完工响应。
 *
 * <p>对应接口设计报告 5.12：提交完工后进入待验收状态。</p>
 */
public record RepairCompleteVO(long id, String status, String finishedAt) {
}
