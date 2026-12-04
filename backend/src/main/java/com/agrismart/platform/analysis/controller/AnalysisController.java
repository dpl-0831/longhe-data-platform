package com.agrismart.platform.analysis.controller;

import com.agrismart.platform.analysis.service.AnalysisService;
import com.agrismart.platform.analysis.vo.EnvironmentAnalysisVO;
import com.agrismart.platform.common.api.ApiResponse;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 环境趋势分析接口。
 *
 * <p>对应接口设计报告 5.21：GET /api/v1/analysis/environment。
 * days 与 startDate/endDate 二选一，查询跨度不超过 30 天。</p>
 */
@RestController
@RequestMapping("/v1/analysis")
public class AnalysisController {

  private final AnalysisService analysisService;

  public AnalysisController(AnalysisService analysisService) {
    this.analysisService = analysisService;
  }

  /**
   * 环境趋势分析。
   *
   * @param plot        地块名称，可为空
   * @param startDate   开始日期（yyyy-MM-dd）
   * @param endDate     结束日期（yyyy-MM-dd）
   * @param days        最近天数（1-30）
   * @param granularity 粒度 hour / day，默认 hour
   * @return 环境趋势分析数据
   */
  @GetMapping("/environment")
  public ApiResponse<EnvironmentAnalysisVO> environment(
      @RequestParam(required = false) String plot,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
      LocalDate startDate,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
      LocalDate endDate,
      @RequestParam(required = false) Integer days,
      @RequestParam(defaultValue = "hour") String granularity) {
    return ApiResponse.success(
        analysisService.analyze(plot, startDate, endDate, days, granularity));
  }
}
