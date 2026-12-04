package com.agrismart.platform.system.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.system.dto.ConfigUpdateRequest;
import com.agrismart.platform.system.service.SystemConfigService;
import com.agrismart.platform.system.vo.ConfigListVO;
import com.agrismart.platform.system.vo.ConfigVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统参数接口。
 *
 * <p>对应接口设计报告 5.3、5.34。</p>
 */
@RestController
@RequestMapping("/v1/system/configs")
public class SystemConfigController {

  private final SystemConfigService configService;

  public SystemConfigController(SystemConfigService configService) {
    this.configService = configService;
  }

  /**
   * 系统参数列表。
   *
   * @param keyword 参数键或说明关键字，可为空
   * @return 参数列表
   */
  @GetMapping
  public ApiResponse<ConfigListVO> list(@RequestParam(required = false) String keyword) {
    return ApiResponse.success(configService.list(keyword));
  }

  /**
   * 修改系统参数。
   *
   * @param configKey  参数键
   * @param request    修改请求
   * @param operatorId 当前登录用户 id
   * @return 修改后的参数
   */
  @PutMapping("/{configKey}")
  public ApiResponse<ConfigVO> update(@PathVariable String configKey,
      @Valid @RequestBody ConfigUpdateRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(configService.update(configKey, request, operatorId));
  }
}
