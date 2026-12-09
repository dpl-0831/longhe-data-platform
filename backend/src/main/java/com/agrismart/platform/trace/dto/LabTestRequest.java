package com.agrismart.platform.trace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * 农残检测记录录入请求。
 *
 * @param batchNo  批次号
 * @param item     检测项目
 * @param result   检测结果 合格/不合格/待检测
 * @param value    实测值，可为空
 * @param standard 标准限值，可为空
 * @param tester   检测机构/人，可为空
 * @param testDate 检测日期
 */
public record LabTestRequest(
    @NotBlank(message = "批次号不能为空")
    @Size(max = 30, message = "批次号不能超过 30 字")
    String batchNo,

    @NotBlank(message = "检测项目不能为空")
    @Size(max = 100, message = "检测项目不能超过 100 字")
    String item,

    @NotBlank(message = "检测结果不能为空")
    @Size(max = 20, message = "检测结果不能超过 20 字")
    String result,

    @Size(max = 50, message = "实测值不能超过 50 字")
    String value,

    @Size(max = 50, message = "标准限值不能超过 50 字")
    String standard,

    @Size(max = 50, message = "检测机构不能超过 50 字")
    String tester,

    @NotNull(message = "检测日期不能为空")
    LocalDate testDate
) {
}
