package com.agrismart.platform.iot.vo;

/**
 * 设备远程控制响应。
 *
 * <p>对应接口设计报告 5.2。</p>
 */
public record CommandCreateVO(
    long commandId,
    String code,
    String deviceId,
    String deviceName,
    String action,
    String actionName,
    String source,
    String operator,
    String result,
    String createdAt,
    String remark
) {
}
