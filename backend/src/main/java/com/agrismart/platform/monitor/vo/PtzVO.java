package com.agrismart.platform.monitor.vo;

/**
 * 云台控制响应。
 *
 * <p>对应接口设计报告 5.23。</p>
 */
public record PtzVO(
    String cameraId,
    String direction,
    int speed,
    String result,
    String executedAt
) {
}
