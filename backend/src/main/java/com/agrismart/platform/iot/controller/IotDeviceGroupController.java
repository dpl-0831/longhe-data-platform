package com.agrismart.platform.iot.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.iot.service.IotDeviceGroupService;
import com.agrismart.platform.iot.vo.DeviceGroupDetailVO;
import com.agrismart.platform.iot.vo.DeviceGroupListVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备分组与联动策略接口。
 *
 * <p>对应接口设计报告 5.11、5.29。</p>
 */
@RestController
@RequestMapping("/v1/iot/device-groups")
public class IotDeviceGroupController {

  private final IotDeviceGroupService groupService;

  public IotDeviceGroupController(IotDeviceGroupService groupService) {
    this.groupService = groupService;
  }

  /**
   * 设备分组列表。
   *
   * @param keyword 分组名称关键字，可为空
   * @return 分组列表
   */
  @GetMapping
  public ApiResponse<DeviceGroupListVO> list(@RequestParam(required = false) String keyword) {
    return ApiResponse.success(groupService.list(keyword));
  }

  /**
   * 设备分组详情与联动策略。
   *
   * @param id 分组编号
   * @return 分组详情
   */
  @GetMapping("/{id}")
  public ApiResponse<DeviceGroupDetailVO> detail(@PathVariable String id) {
    return ApiResponse.success(groupService.detail(id));
  }
}
