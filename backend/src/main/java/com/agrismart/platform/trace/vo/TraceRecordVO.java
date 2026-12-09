package com.agrismart.platform.trace.vo;

/**
 * 溯源生长记录。
 *
 * <p>对应 trace_record，按记录日期升序返回，构成扫码页的生长过程时间线。</p>
 *
 * @param id      记录 id
 * @param date    记录日期
 * @param content 记录内容
 */
public record TraceRecordVO(
    long id,
    String date,
    String content
) {
}
