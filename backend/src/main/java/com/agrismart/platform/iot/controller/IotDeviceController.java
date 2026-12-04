package com.agrismart.platform.iot.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.iot.dto.DeviceCreateRequest;
import com.agrismart.platform.iot.dto.DeviceUpdateRequest;
import com.agrismart.platform.iot.service.IotDeviceService;
import com.agrismart.platform.iot.vo.DeviceCreateVO;
import com.agrismart.platform.iot.vo.DeviceDetailVO;
import com.agrismart.platform.iot.vo.DeviceListVO;
import com.agrismart.platform.iot.vo.DeviceUpdateVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备管理接口。
 *
 * <p>对应接口设计报告 5.9、5.10、5.27、5.28：设备列表、新增、详情遥测、
 * 编辑与删除。</p>
 */
@RestController
@RequestMapping("/v1/iot/devices")
public class IotDeviceController {

  private final IotDeviceService deviceService;

  public IotDeviceController(IotDeviceService deviceService) {
    this.deviceService = deviceService;
  }

  /**
   * 设备列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param status  状态过滤，可为空
   * @param keyword 名称或 MAC 关键字，可为空
   * @return 设备列表
   */
  @GetMapping
  public ApiResponse<DeviceListVO> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword) {
    return ApiResponse.success(deviceService.list(page, size, status, keyword));
  }

  /**
   * 新增设备。
   *
   * @param request 新增请求
   * @return 设备编号、状态与接入时间
   */
  @PostMapping
  public ApiResponse<DeviceCreateVO> create(@Valid @RequestBody DeviceCreateRequest request) {
    return ApiResponse.success(deviceService.create(request));
  }

  /**
   * 设备详情与遥测。
   *
   * @param id 设备编号
   * @return 设备详情
   */
  @GetMapping("/{id}")
  public ApiResponse<DeviceDetailVO> detail(@PathVariable String id) {
    return ApiResponse.success(deviceService.detail(id));
  }

  /**
   * 编辑设备。
   *
   * @param id      设备编号
   * @param request 编辑请求
   * @return 保存后的设备信息
   */
  @PutMapping("/{id}")
  public ApiResponse<DeviceUpdateVO> update(@PathVariable String id,
      @Valid @RequestBody DeviceUpdateRequest request) {
    return ApiResponse.success(deviceService.update(id, request));
  }

  /**
   * 删除设备。
   *
   * @param id 设备编号
   * @return 空数据响应
   */
  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable String id) {
    deviceService.delete(id);
    return ApiResponse.success(null);
  }
}
