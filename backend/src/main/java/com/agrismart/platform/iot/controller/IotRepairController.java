package com.agrismart.platform.iot.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.iot.dto.RepairAssignRequest;
import com.agrismart.platform.iot.dto.RepairCompleteRequest;
import com.agrismart.platform.iot.dto.RepairVerifyRequest;
import com.agrismart.platform.iot.service.IotRepairService;
import com.agrismart.platform.iot.vo.RepairAcceptVO;
import com.agrismart.platform.iot.vo.RepairAssignVO;
import com.agrismart.platform.iot.vo.RepairCompleteVO;
import com.agrismart.platform.iot.vo.RepairListVO;
import com.agrismart.platform.iot.vo.RepairVerifyVO;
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
 * 设备维修工单接口。
 *
 * <p>对应接口设计报告 5.12、5.24、5.25、5.26：工单列表、派单、接单、
 * 完工提交与验收。</p>
 */
@RestController
@RequestMapping("/v1/iot/repairs")
public class IotRepairController {

  private final IotRepairService repairService;

  public IotRepairController(IotRepairService repairService) {
    this.repairService = repairService;
  }

  /**
   * 维修工单列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param status  状态过滤，可为空
   * @param keyword 工单号或设备名称关键字，可为空
   * @param level   紧急程度，可为空
   * @return 工单列表
   */
  @GetMapping
  public ApiResponse<RepairListVO> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String level) {
    return ApiResponse.success(repairService.list(page, size, status, keyword, level));
  }

  /**
   * 派单。
   *
   * @param id      工单 id
   * @param request 派单请求
   * @return 派单结果
   */
  @PostMapping("/{id}/assign")
  public ApiResponse<RepairAssignVO> assign(@PathVariable long id,
      @Valid @RequestBody RepairAssignRequest request) {
    return ApiResponse.success(repairService.assign(id, request));
  }

  /**
   * 接单（无请求体）。
   *
   * @param id     工单 id
   * @param userId 当前登录用户 id
   * @return 接单结果
   */
  @PostMapping("/{id}/accept")
  public ApiResponse<RepairAcceptVO> accept(@PathVariable long id,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId) {
    return ApiResponse.success(repairService.accept(id, userId));
  }

  /**
   * 提交完工，仅被派单人可操作。
   *
   * @param id      工单 id
   * @param request 完工请求
   * @param userId  当前登录用户 id
   * @return 完工结果
   */
  @PostMapping("/{id}/complete")
  public ApiResponse<RepairCompleteVO> complete(@PathVariable long id,
      @Valid @RequestBody RepairCompleteRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId) {
    return ApiResponse.success(repairService.complete(id, request, userId));
  }

  /**
   * 验收。
   *
   * @param id      工单 id
   * @param request 验收请求
   * @param userId  当前登录用户 id
   * @return 验收结果
   */
  @PostMapping("/{id}/verify")
  public ApiResponse<RepairVerifyVO> verify(@PathVariable long id,
      @Valid @RequestBody RepairVerifyRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId) {
    return ApiResponse.success(repairService.verify(id, request, userId));
  }
}
