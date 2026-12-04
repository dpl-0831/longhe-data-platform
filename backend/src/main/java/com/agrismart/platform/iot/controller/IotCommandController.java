package com.agrismart.platform.iot.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.iot.dto.DeviceCommandRequest;
import com.agrismart.platform.iot.service.IotCommandService;
import com.agrismart.platform.iot.vo.CommandCreateVO;
import com.agrismart.platform.iot.vo.CommandListVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 设备远程控制接口。
 *
 * <p>对应接口设计报告 5.2、5.30：下发控制指令与查询指令记录。</p>
 */
@RestController
@RequestMapping("/v1/iot")
public class IotCommandController {

  private final IotCommandService commandService;

  public IotCommandController(IotCommandService commandService) {
    this.commandService = commandService;
  }

  /**
   * 下发控制指令。
   *
   * @param deviceCode     设备编号
   * @param request        控制请求
   * @param userId         当前登录用户 id
   * @param idempotencyKey 幂等键，可为空
   * @return 指令执行结果
   */
  @PostMapping("/devices/{id}/commands")
  public ApiResponse<CommandCreateVO> create(@PathVariable String id,
      @Valid @RequestBody DeviceCommandRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long userId,
      @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey) {
    return ApiResponse.success(commandService.create(id, request, userId, idempotencyKey));
  }

  /**
   * 控制指令记录。
   *
   * @param page       页码，默认 1
   * @param size       每页条数，默认 10
   * @param deviceId   设备编号，可为空
   * @param result     执行结果，可为空
   * @param keyword    关键字，可为空
   * @param startDate  开始日期，可为空
   * @param endDate    结束日期，可为空
   * @return 指令列表
   */
  @GetMapping("/commands")
  public ApiResponse<CommandListVO> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String deviceId,
      @RequestParam(required = false) String result,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
      LocalDate startDate,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
      LocalDate endDate) {
    return ApiResponse.success(commandService.list(
        page, size, deviceId, result, keyword, startDate, endDate));
  }
}
