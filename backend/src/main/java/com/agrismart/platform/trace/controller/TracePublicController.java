package com.agrismart.platform.trace.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.trace.service.TracePublicService;
import com.agrismart.platform.trace.vo.PublicTraceVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消费者扫码溯源接口（免登录）。
 *
 * <p>最终路径为 /api/v1/public/trace/{code}，已在 AuthInterceptor 与
 * AuthorizationRules 中双重放行。无效溯源码返回 40402。</p>
 */
@RestController
@RequestMapping("/v1/public/trace")
public class TracePublicController {

  private final TracePublicService tracePublicService;

  public TracePublicController(TracePublicService tracePublicService) {
    this.tracePublicService = tracePublicService;
  }

  /**
   * 扫码查询溯源信息。
   *
   * @param code 溯源码
   * @return 溯源信息
   */
  @GetMapping("/{code}")
  public ApiResponse<PublicTraceVO> h5(@PathVariable String code) {
    return ApiResponse.success(tracePublicService.h5(code));
  }
}
