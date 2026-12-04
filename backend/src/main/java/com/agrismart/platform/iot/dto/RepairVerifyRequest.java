package com.agrismart.platform.iot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 维修工单验收请求。
 *
 * <p>对应接口设计报告 5.26：result 取 pass 或 reject，驳回后回到待验收状态。</p>
 */
public record RepairVerifyRequest(
    @NotBlank(message = "验收结果不能为空")
    @Pattern(regexp = "^(pass|reject)$", message = "验收结果仅支持 pass 或 reject")
    String result,

    @Size(max = 500, message = "验收意见不能超过500个字符")
    String remark
) {
}
