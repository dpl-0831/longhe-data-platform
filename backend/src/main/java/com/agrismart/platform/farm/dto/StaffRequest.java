package com.agrismart.platform.farm.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 员工档案新增/编辑请求。
 *
 * <p>no 为空时由服务端按 YG-xxx 规则生成；post 仅支持 农户/工人/技术员；
 * status 为空时新增默认 active。</p>
 *
 * @param no         工号，可为空
 * @param name        姓名
 * @param post        岗位
 * @param parkId      所属园区 id
 * @param phone       手机号
 * @param monthHours  本月工时
 * @param status      active/resigned
 */
public record StaffRequest(
    @Size(max = 20, message = "工号不能超过20个字符")
    String no,

    @NotBlank(message = "员工姓名不能为空")
    @Size(max = 50, message = "员工姓名不能超过50个字符")
    String name,

    @NotBlank(message = "岗位不能为空")
    String post,

    @NotNull(message = "所属园区不能为空")
    Long parkId,

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    String phone,

    @DecimalMin(value = "0", message = "本月工时不能为负数")
    BigDecimal monthHours,

    String status
) {
}
