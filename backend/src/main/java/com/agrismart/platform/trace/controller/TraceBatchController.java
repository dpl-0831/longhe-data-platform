package com.agrismart.platform.trace.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.trace.dto.BatchRequest;
import com.agrismart.platform.trace.service.TraceService;
import com.agrismart.platform.trace.vo.BatchDetailVO;
import com.agrismart.platform.trace.vo.BatchVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 采收批次接口。
 *
 * <p>对应质量安全溯源的批次登记与查询：列表、登记、详情与编辑。
 * 最终路径为 /api/v1/trace/batches。</p>
 */
@RestController
@RequestMapping("/v1/trace/batches")
public class TraceBatchController {

  private final TraceService traceService;

  public TraceBatchController(TraceService traceService) {
    this.traceService = traceService;
  }

  /**
   * 批次列表。
   *
   * @param page     页码，默认 1
   * @param size     每页条数，默认 10
   * @param status   检测状态 tested/untested，可为空
   * @param parcelId 地块 id，可为空
   * @param keyword  批次号/作物关键字，可为空
   * @return 批次分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<BatchVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) Long parcelId,
      @RequestParam(required = false) String keyword) {
    return ApiResponse.success(traceService.list(page, size, status, parcelId, keyword));
  }

  /**
   * 登记批次。
   *
   * @param request 登记请求
   * @return 登记后的批次
   */
  @PostMapping
  public ApiResponse<BatchVO> create(@Valid @RequestBody BatchRequest request) {
    return ApiResponse.success(traceService.create(request));
  }

  /**
   * 批次详情。
   *
   * @param batchNo 批次号
   * @return 批次详情
   */
  @GetMapping("/{batchNo}")
  public ApiResponse<BatchDetailVO> detail(@PathVariable String batchNo) {
    return ApiResponse.success(traceService.detail(batchNo));
  }

  /**
   * 编辑批次。
   *
   * @param batchNo 批次号
   * @param request 编辑请求
   * @return 编辑后的批次
   */
  @PutMapping("/{batchNo}")
  public ApiResponse<BatchVO> update(@PathVariable String batchNo,
      @Valid @RequestBody BatchRequest request) {
    return ApiResponse.success(traceService.update(batchNo, request));
  }
}
