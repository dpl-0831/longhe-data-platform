package com.agrismart.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/**
 * 请求体 DTO 集合。日期格式统一 yyyy-MM-dd，业务层再做真实日期校验。
 */
public final class Requests {

    private Requests() {
    }

    public record PlanCreate(
            @NotBlank(message = "计划名称不能为空")
            @Size(min = 2, max = 50, message = "计划名称长度必须为 2～50 字") String name,
            @NotBlank(message = "地块不能为空") String parcelId,
            @NotBlank(message = "计划日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "计划日期格式应为 yyyy-MM-dd") String planDate,
            @NotBlank(message = "执行人不能为空") String workerId,
            @NotBlank(message = "作业内容不能为空")
            @Size(max = 500, message = "作业内容不能超过 500 字") String content,
            @Pattern(regexp = "高|中|低", message = "优先级只能是高、中、低") String priority,
            @Size(max = 500, message = "备注不能超过 500 字") String remark
    ) {
    }

    public record PlanUpdate(
            @Size(min = 2, max = 50, message = "计划名称长度必须为 2～50 字") String name,
            String parcelId,
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "计划日期格式应为 yyyy-MM-dd") String planDate,
            String workerId,
            @Size(max = 500, message = "作业内容不能超过 500 字") String content,
            @Pattern(regexp = "高|中|低", message = "优先级只能是高、中、低") String priority,
            @Size(max = 500, message = "备注不能超过 500 字") String remark,
            Integer version
    ) {
    }

    public record Assign(
            @NotBlank(message = "执行人不能为空") String workerId,
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "截止日期格式应为 yyyy-MM-dd") String deadline,
            @Size(max = 500, message = "备注不能超过 500 字") String remark
    ) {
    }

    public record Complete(
            @Size(max = 500, message = "备注不能超过 500 字") String remark,
            @Size(max = 50, message = "作业类型不能超过 50 字") String workType,
            @Size(max = 500, message = "作业内容不能超过 500 字") String content,
            @Size(max = 100, message = "农资名称不能超过 100 字") String material,
            Double quantity,
            @Size(max = 20, message = "单位不能超过 20 字") String unit,
            @Size(max = 9, message = "现场照片最多 9 张") List<String> photos
    ) {
    }

    public record Inventory(
            @NotBlank(message = "类型不能为空")
            @Pattern(regexp = "(?i)IN|OUT", message = "type 只能是 IN 或 OUT") String type,
            @NotBlank(message = "农资不能为空") String materialId,
            @NotNull(message = "数量不能为空") @Positive(message = "数量必须大于 0") Double qty,
            @NotBlank(message = "单位不能为空")
            @Size(max = 20, message = "单位不能超过 20 字") String unit,
            @Size(max = 100, message = "农资批次号不能超过 100 字") String batchNo,
            @NotBlank(message = "供应商或领用人不能为空")
            @Size(max = 100, message = "供应商或领用人不能超过 100 字") String party,
            String parcelId,
            @Size(max = 500, message = "备注不能超过 500 字") String remark
    ) {
    }

    public record BatchCreate(
            @NotBlank(message = "批次号不能为空")
            @Size(max = 100, message = "批次号不能超过 100 字") String batchNo,
            @NotBlank(message = "产品不能为空")
            @Size(max = 100, message = "产品名称不能超过 100 字") String product,
            @NotBlank(message = "地块不能为空") String parcelId,
            @NotBlank(message = "采收日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "采收日期格式应为 yyyy-MM-dd") String harvestDate,
            @NotNull(message = "采收数量不能为空") @Positive(message = "采收数量必须大于 0") Double harvestQty,
            @NotBlank(message = "单位不能为空")
            @Size(max = 20, message = "单位不能超过 20 字") String unit,
            @NotBlank(message = "登记人不能为空") String operator,
            @Size(max = 9, message = "现场照片最多 9 张") List<String> photos
    ) {
    }

    public record LabTestCreate(
            @NotBlank(message = "批次号不能为空") String batchNo,
            @NotBlank(message = "检测结果不能为空") String result,
            @NotBlank(message = "检测机构不能为空")
            @Size(max = 100, message = "检测机构不能超过 100 字") String agency,
            @NotBlank(message = "检测日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "检测日期格式应为 yyyy-MM-dd") String testDate,
            @Size(max = 100, message = "检测项不能超过 100 字") String item,
            @Size(max = 100, message = "检测值不能超过 100 字") String value,
            @Size(max = 100, message = "检测标准不能超过 100 字") String standard,
            @Size(max = 500, message = "报告地址不能超过 500 字") String reportUrl
    ) {
    }

    public record TraceCodeCreate(
            @NotBlank(message = "批次号不能为空") String batchNo
    ) {
    }

    public record TraceConfigSave(
            @NotBlank(message = "溯源说明不能为空")
            @Size(max = 500, message = "溯源说明不能超过 500 字") String description,
            @Size(max = 9, message = "溯源图片最多 9 张") List<String> images,
            @Size(max = 500, message = "视频地址不能超过 500 字") String video,
            @Size(max = 100, message = "企业名称不能超过 100 字") String company,
            Boolean published
    ) {
    }

    public record ExportTaskCreate(
            @NotBlank(message = "任务名称不能为空")
            @Size(min = 2, max = 50, message = "任务名称长度必须为 2～50 字") String name,
            @NotBlank(message = "数据类型不能为空") String type,
            @NotBlank(message = "开始日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "开始日期格式应为 yyyy-MM-dd") String startDate,
            @NotBlank(message = "结束日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "结束日期格式应为 yyyy-MM-dd") String endDate,
            @NotBlank(message = "导出格式不能为空") String format,
            Map<String, Object> filters
    ) {
    }
}
