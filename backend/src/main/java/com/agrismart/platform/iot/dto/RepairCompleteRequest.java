package com.agrismart.platform.iot.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 维修工单完工请求。
 *
 * <p>对应接口设计报告 5.12：完工照片 1–3 张必填，故障原因与处理过程必填，
 * hours 为维修工时（小时）。</p>
 */
public record RepairCompleteRequest(
    @NotEmpty(message = "完工照片不能为空")
    @Size(min = 1, max = 3, message = "完工照片须为1-3张")
    List<@NotBlank(message = "照片地址不能为空") String> photos,

    @NotBlank(message = "故障原因不能为空")
    @Size(max = 500, message = "故障原因不能超过500个字符")
    String faultReason,

    @NotBlank(message = "处理过程不能为空")
    @Size(max = 500, message = "处理过程不能超过500个字符")
    String repairDesc,

    @Size(max = 200, message = "更换配件不能超过200个字符")
    String parts,

    @DecimalMin(value = "0.0", message = "维修工时不能为负数")
    @DecimalMax(value = "999.9", message = "维修工时超出允许范围")
    Double hours
) {
}
