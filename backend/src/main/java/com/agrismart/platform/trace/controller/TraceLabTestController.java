package com.agrismart.platform.trace.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.trace.dto.LabTestRequest;
import com.agrismart.platform.trace.service.TraceService;
import com.agrismart.platform.trace.vo.LabTestVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农残检测录入接口。
 *
 * <p>最终路径为 /api/v1/trace/lab-tests，录入后回写批次检测状态。</p>
 */
@RestController
@RequestMapping("/v1/trace/lab-tests")
public class TraceLabTestController {

  private final TraceService traceService;

  public TraceLabTestController(TraceService traceService) {
    this.traceService = traceService;
  }

  /**
   * 录入农残检测记录。
   *
   * @param request 检测录入请求
   * @return 新增的检测记录
   */
  @PostMapping
  public ApiResponse<LabTestVO> create(@Valid @RequestBody LabTestRequest request) {
    return ApiResponse.success(traceService.createLabTest(request));
  }
}
