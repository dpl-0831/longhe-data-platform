package com.agrismart.platform.trace.vo;

/**
 * 农残检测记录。
 *
 * <p>对应 trace_lab_test。</p>
 *
 * @param id       检测记录 id
 * @param item     检测项目
 * @param result   检测结果 合格/不合格/待检测
 * @param value    实测值，未填写为空串
 * @param standard 标准限值，未填写为空串
 * @param tester   检测机构/人，未填写为空串
 * @param testDate 检测日期
 */
public record LabTestVO(
    long id,
    String item,
    String result,
    String value,
    String standard,
    String tester,
    String testDate
) {
}
