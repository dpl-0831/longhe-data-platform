package com.agrismart.platform.trace.vo;

/**
 * 溯源二维码。
 *
 * <p>对应 trace_qrcode，code 形如 {批次号}-0001。</p>
 *
 * @param id         溯源码 id
 * @param code       溯源码
 * @param createdAt  生成时间
 * @param scanCount  累计扫码次数
 */
public record TraceCodeVO(
    long id,
    String code,
    String createdAt,
    int scanCount
) {
}
