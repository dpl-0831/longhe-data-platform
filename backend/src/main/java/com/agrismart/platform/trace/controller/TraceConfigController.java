package com.agrismart.platform.trace.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.trace.dto.TraceConfigRequest;
import com.agrismart.platform.trace.service.TraceService;
import com.agrismart.platform.trace.vo.TraceConfigVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 扫码页展示配置接口。
 *
 * <p>最终路径为 /api/v1/trace/config/{batchNo}。</p>
 */
@RestController
@RequestMapping("/v1/trace/config")
public class TraceConfigController {

  private final TraceService traceService;

  public TraceConfigController(TraceService traceService) {
    this.traceService = traceService;
  }

  /**
   * 保存扫码页展示配置。
   *
   * @param batchNo 批次号
   * @param request 配置请求
   * @return 保存后的配置
   */
  @PutMapping("/{batchNo}")
  public ApiResponse<TraceConfigVO> save(@PathVariable String batchNo,
      @Valid @RequestBody TraceConfigRequest request) {
    return ApiResponse.success(traceService.saveConfig(batchNo, request));
  }
}
