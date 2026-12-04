package com.agrismart.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.Map;

/**
 * 请求体 DTO 集合。日期格式统一 yyyy-MM-dd，业务层再做真实日期校验。
 */
public final class Requests {

    private Requests() {
    }

    public record PlanCreate(
            @NotBlank(message = "计划名称不能为空") String name,
            @NotBlank(message = "地块不能为空") String parcelId,
            @NotBlank(message = "计划日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "计划日期格式应为 yyyy-MM-dd") String planDate,
            @NotBlank(message = "执行人不能为空") String workerId,
            @NotBlank(message = "作业内容不能为空") String content,
            String priority,
            String remark
    ) {
    }

    public record PlanUpdate(
            String name,
            String parcelId,
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "计划日期格式应为 yyyy-MM-dd") String planDate,
            String workerId,
            String content,
            String priority,
            String remark,
            Integer version
    ) {
    }

    public record Assign(
            @NotBlank(message = "执行人不能为空") String workerId,
            String deadline,
            String remark
    ) {
    }

    public record Complete(
            String remark,
            String workType,
            String content,
            String material,
            Double quantity,
            String unit
    ) {
    }

    public record Inventory(
            @NotBlank(message = "类型不能为空") String type,
            @NotBlank(message = "农资不能为空") String materialId,
            @NotNull(message = "数量不能为空") @Positive(message = "数量必须大于 0") Double qty,
            @NotBlank(message = "单位不能为空") String unit,
            String batchNo,
            @NotBlank(message = "供应商或领用人不能为空") String party,
            String parcelId,
            String remark
    ) {
    }

    public record BatchCreate(
            @NotBlank(message = "批次号不能为空") String batchNo,
            @NotBlank(message = "产品不能为空") String product,
            @NotBlank(message = "地块不能为空") String parcelId,
            @NotBlank(message = "采收日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "采收日期格式应为 yyyy-MM-dd") String harvestDate,
            @NotNull(message = "采收数量不能为空") @Positive(message = "采收数量必须大于 0") Double harvestQty,
            @NotBlank(message = "单位不能为空") String unit,
            @NotBlank(message = "登记人不能为空") String operator,
            List<String> photos
    ) {
    }

    public record LabTestCreate(
            @NotBlank(message = "批次号不能为空") String batchNo,
            @NotBlank(message = "检测结果不能为空") String result,
            @NotBlank(message = "检测机构不能为空") String agency,
            @NotBlank(message = "检测日期不能为空")
            @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}", message = "检测日期格式应为 yyyy-MM-dd") String testDate,
            String item,
            String value,
            String standard,
            String reportUrl
    ) {
    }

    public record TraceCodeCreate(
            @NotBlank(message = "批次号不能为空") String batchNo
    ) {
    }

    public record TraceConfigSave(
            @NotBlank(message = "溯源说明不能为空") String description,
            List<String> images,
            String video,
            String company,
            Boolean published
    ) {
    }

    public record ExportTaskCreate(
            @NotBlank(message = "任务名称不能为空") String name,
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
