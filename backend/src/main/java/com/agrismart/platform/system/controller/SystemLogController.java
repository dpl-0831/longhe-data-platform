package com.agrismart.platform.system.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.system.service.SystemLogService;
import com.agrismart.platform.system.vo.LogListVO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志接口。
 *
 * <p>对应接口设计报告 5.15。</p>
 */
@RestController
@RequestMapping("/v1/system/logs")
public class SystemLogController {

  private final SystemLogService logService;

  public SystemLogController(SystemLogService logService) {
    this.logService = logService;
  }

  /**
   * 操作日志查询。
   *
   * @param page      页码，默认 1
   * @param size      每页条数，默认 10
   * @param keyword   人员/模块关键字，可为空
   * @param module    操作模块，可为空
   * @param status    执行结果，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 日志列表
   */
  @GetMapping
  public ApiResponse<LogListVO> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String module,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
      LocalDate startDate,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
      LocalDate endDate) {
    return ApiResponse.success(logService.list(page, size, keyword, module, status,
        startDate, endDate));
  }
}
