package com.agrismart.platform.alert.controller;

import com.agrismart.platform.alert.dto.AlertArchiveRequest;
import com.agrismart.platform.alert.dto.AlertAssignRequest;
import com.agrismart.platform.alert.dto.AlertHandleRequest;
import com.agrismart.platform.alert.service.AlertService;
import com.agrismart.platform.alert.vo.AlertStatsVO;
import com.agrismart.platform.alert.vo.AlertVO;
import com.agrismart.platform.common.api.ApiResponse;

import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.farm.vo.PageVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 告警记录接口。
 *
 * <p>对应告警消息中心：列表、详情、统计，以及认领、派单、处理、归档四种处置流转。
 * 最终路径为 /api/v1/alerts。</p>
 */
@RestController
@RequestMapping("/v1/alerts")
public class AlertController {

  private final AlertService alertService;

  public AlertController(AlertService alertService) {
    this.alertService = alertService;
  }

  /**
   * 告警列表。
   *
   * @param page      页码，默认 1
   * @param size      每页条数，默认 10
   * @param level     等级 info/serious/urgent，可为空
   * @param status    状态 unhandled/dispatched/processing/archived，可为空
   * @param keyword   编号/标题/描述关键字，可为空
   * @param startDate 发生日期起，可为空
   * @param endDate   发生日期止，可为空
   * @return 告警分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<AlertVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String level,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) LocalDate startDate,
      @RequestParam(required = false) LocalDate endDate) {
    return ApiResponse.success(
        alertService.list(page, size, level, status, keyword, startDate, endDate));
  }

  /**
   * 告警统计：状态分布、当日新增与等级分布。
   *
   * @return 统计结果
   */
  @GetMapping("/stats")
  public ApiResponse<AlertStatsVO> stats() {
    return ApiResponse.success(alertService.stats());
  }

  /**
   * 告警详情：返回处理时间线并标记已读。
   *
   * @param id 告警 id
   * @return 告警详情
   */
  @GetMapping("/{id}")
  public ApiResponse<AlertVO> detail(@PathVariable long id) {
    return ApiResponse.success(alertService.detail(id));
  }

  /**
   * 认领告警。
   *
   * @param id     告警 id
   * @param userId 当前登录用户 id
   * @return 流转后的告警
   */
  @PostMapping("/{id}/claim")
  public ApiResponse<AlertVO> claim(@PathVariable long id,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId) {
    return ApiResponse.success(alertService.claim(id, userId));
  }

  /**
   * 派单告警。
   *
   * @param id      告警 id
   * @param request 派单请求
   * @return 流转后的告警
   */
  @PostMapping("/{id}/assign")
  public ApiResponse<AlertVO> assign(@PathVariable long id,
      @Valid @RequestBody AlertAssignRequest request) {
    return ApiResponse.success(alertService.assign(id, request));
  }

  /**
   * 处理告警：填写处理意见与结果。
   *
   * @param id      告警 id
   * @param request 处理请求
   * @return 流转后的告警
   */
  @PostMapping("/{id}/handle")
  public ApiResponse<AlertVO> handle(@PathVariable long id,
      @Valid @RequestBody AlertHandleRequest request) {
    return ApiResponse.success(alertService.handle(id, request));
  }

  /**
   * 归档告警。
   *
   * @param id      告警 id
   * @param request 归档请求
   * @return 流转后的告警
   */
  @PostMapping("/{id}/archive")
  public ApiResponse<AlertVO> archive(@PathVariable long id,
      @Valid @RequestBody AlertArchiveRequest request) {
    return ApiResponse.success(alertService.archive(id, request));
  }
}
