package com.agrismart.platform.trace.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.trace.dto.TraceCodeRequest;
import com.agrismart.platform.trace.service.TraceService;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 溯源码生成接口。
 *
 * <p>最终路径为 /api/v1/trace/codes，编号形如 {批次号}-0001。</p>
 */
@RestController
@RequestMapping("/v1/trace/codes")
public class TraceCodeController {

  private final TraceService traceService;

  public TraceCodeController(TraceService traceService) {
    this.traceService = traceService;
  }

  /**
   * 生成溯源码。
   *
   * @param request 生成请求
   * @return 生成的溯源码列表
   */
  @PostMapping
  public ApiResponse<List<String>> create(@Valid @RequestBody TraceCodeRequest request) {
    return ApiResponse.success(traceService.createCodes(request));
  }
}
