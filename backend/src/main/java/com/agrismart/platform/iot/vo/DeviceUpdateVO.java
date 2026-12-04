package com.agrismart.platform.iot.vo;

/**
 * 编辑设备响应。
 *
 * <p>对应接口设计报告 5.27：返回保存后的设备信息与更新时间。</p>
 */
public record DeviceUpdateVO(
    String id,
    String name,
    String type,
    String greenhouse,
    String mac,
    String updatedAt
) {
}
