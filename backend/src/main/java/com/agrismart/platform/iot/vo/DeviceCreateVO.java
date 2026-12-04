package com.agrismart.platform.iot.vo;

/**
 * 新增设备响应。
 *
 * <p>对应接口设计报告 5.10：返回设备编号、初始状态与接入时间。</p>
 */
public record DeviceCreateVO(String id, String status, String accessTime) {
}
