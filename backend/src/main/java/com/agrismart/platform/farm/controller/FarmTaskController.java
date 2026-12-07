package com.agrismart.platform.farm.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.farm.dto.TaskAssignRequest;
import com.agrismart.platform.farm.dto.TaskCompleteRequest;
import com.agrismart.platform.farm.service.FarmTaskService;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.TaskVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农事工单接口。
 *
 * <p>最终路径为 /api/v1/farm/tasks，提供工单分页查询、详情、派工/改派与完工打卡。
 * 农户角色的列表仅返回本人（手机号匹配员工档案）的工单。</p>
 */
@RestController
@RequestMapping("/v1/farm/tasks")
public class FarmTaskController {

  private final FarmTaskService taskService;

  public FarmTaskController(FarmTaskService taskService) {
    this.taskService = taskService;
  }

  /**
   * 工单列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param status  状态过滤，可为空
   * @param keyword 工单编号/名称关键字，可为空
   * @param workerId 执行人过滤，可为空
   * @param userId  当前登录用户 id（农户过滤使用）
   * @param role    当前登录角色
   * @return 工单分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<TaskVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Long workerId,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId,
      @RequestAttribute(name = AuthInterceptor.ATTR_ROLE, required = false) String role) {
    return ApiResponse.success(taskService.list(page, size, status, keyword, workerId, userId, role));
  }

  /**
   * 工单详情。
   *
   * @param id 工单 id
   * @return 工单记录
   */
  @GetMapping("/{id}")
  public ApiResponse<TaskVO> detail(@PathVariable long id) {
    return ApiResponse.success(taskService.detail(id));
  }

  /**
   * 派工/改派。
   *
   * @param id      工单 id
   * @param request 派工请求
   * @return 派工后的工单
   */
  @PostMapping("/{id}/assign")
  public ApiResponse<TaskVO> assign(@PathVariable long id,
      @Valid @RequestBody TaskAssignRequest request) {
    return ApiResponse.success(taskService.assign(id, request));
  }

  /**
   * 完工打卡。
   *
   * @param id      工单 id
   * @param request 完工请求
   * @return 完工后的工单
   */
  @PostMapping("/{id}/complete")
  public ApiResponse<TaskVO> complete(@PathVariable long id,
      @Valid @RequestBody(required = false) TaskCompleteRequest request) {
    TaskCompleteRequest resolved = request == null
        ? new TaskCompleteRequest(null, null, null) : request;
    return ApiResponse.success(taskService.complete(id, resolved));
  }
}
