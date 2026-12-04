package com.agrismart.platform.monitor.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.monitor.dto.PtzRequest;
import com.agrismart.platform.monitor.service.MonitorService;
import com.agrismart.platform.monitor.vo.CameraListVO;
import com.agrismart.platform.monitor.vo.PtzVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 视频监控接口。
 *
 * <p>对应接口设计报告 5.22、5.23：摄像头列表与云台控制。</p>
 */
@RestController
@RequestMapping("/v1/monitor")
public class MonitorCameraController {

  private final MonitorService monitorService;

  public MonitorCameraController(MonitorService monitorService) {
    this.monitorService = monitorService;
  }

  /**
   * 摄像头列表。
   *
   * @param groupId 分组标识，可为空
   * @param keyword 名称关键字，可为空
   * @param online  在线状态，可为空
   * @return 摄像头列表
   */
  @GetMapping("/cameras")
  public ApiResponse<CameraListVO> cameras(
      @RequestParam(required = false) String groupId,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Boolean online) {
    return ApiResponse.success(monitorService.list(groupId, keyword, online));
  }

  /**
   * 云台控制。
   *
   * @param id      摄像头标识
   * @param request 控制请求
   * @return 执行结果
   */
  @PostMapping("/cameras/{id}/ptz")
  public ApiResponse<PtzVO> ptz(@PathVariable String id,
      @Valid @RequestBody PtzRequest request) {
    return ApiResponse.success(monitorService.ptz(id, request));
  }
}
