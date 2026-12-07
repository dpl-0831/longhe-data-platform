package com.agrismart.platform.farm.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.dto.PlanRequest;
import com.agrismart.platform.farm.service.FarmPlanService;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.PlanVO;
import com.agrismart.platform.farm.vo.TaskVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农事计划接口。
 *
 * <p>最终路径为 /api/v1/farm/plans，提供计划分页查询、详情、新增、编辑、删除
 * 与计划下达（生成待接单工单）。</p>
 */
@RestController
@RequestMapping("/v1/farm/plans")
public class FarmPlanController {

  private final FarmPlanService planService;

  public FarmPlanController(FarmPlanService planService) {
    this.planService = planService;
  }

  /**
   * 计划列表。
   *
   * @param page      页码，默认 1
   * @param size      每页条数，默认 10
   * @param status    状态过滤，可为空
   * @param keyword   关键字，可为空
   * @param parcelId  地块过滤，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 计划分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<PlanVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Long parcelId,
      @RequestParam(required = false) LocalDate startDate,
      @RequestParam(required = false) LocalDate endDate) {
    return ApiResponse.success(
        planService.list(page, size, status, keyword, parcelId, startDate, endDate));
  }

  /**
   * 计划详情。
   *
   * @param id 计划 id
   * @return 计划记录
   */
  @GetMapping("/{id}")
  public ApiResponse<PlanVO> detail(@PathVariable long id) {
    return ApiResponse.success(planService.detail(id));
  }

  /**
   * 新增计划。
   *
   * @param request 新增请求
   * @return 新增后的计划
   */
  @PostMapping
  public ApiResponse<PlanVO> create(@Valid @RequestBody PlanRequest request) {
    return ApiResponse.success(planService.create(request));
  }

  /**
   * 编辑计划。
   *
   * @param id      计划 id
   * @param request 编辑请求
   * @return 编辑后的计划
   */
  @PutMapping("/{id}")
  public ApiResponse<PlanVO> update(@PathVariable long id,
      @Valid @RequestBody PlanRequest request) {
    return ApiResponse.success(planService.update(id, request));
  }

  /**
   * 删除计划。
   *
   * @param id 计划 id
   * @return 空数据响应
   */
  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable long id) {
    planService.delete(id);
    return ApiResponse.success(null);
  }

  /**
   * 下达计划，生成待接单工单。
   *
   * @param id 计划 id
   * @return 生成的工单
   */
  @PostMapping("/{id}/dispatch")
  public ApiResponse<TaskVO> dispatch(@PathVariable long id) {
    return ApiResponse.success(planService.dispatch(id));
  }
}
