package com.agrismart.platform.system.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.system.dto.ThirdPartyRequest;
import com.agrismart.platform.system.service.ThirdPartyService;
import com.agrismart.platform.system.vo.ThirdPartyListVO;
import com.agrismart.platform.system.vo.ThirdPartyTestVO;
import com.agrismart.platform.system.vo.ThirdPartyVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 第三方配置接口。
 *
 * <p>对应接口设计报告 5.17、5.35 与 3.3：配置查询、保存与测试连接。</p>
 */
@RestController
@RequestMapping("/v1/system/third-parties")
public class ThirdPartyController {

  private final ThirdPartyService thirdPartyService;

  public ThirdPartyController(ThirdPartyService thirdPartyService) {
    this.thirdPartyService = thirdPartyService;
  }

  /**
   * 第三方配置列表。
   *
   * @param keyword 名称关键字，可为空
   * @param type    配置类型，可为空
   * @return 配置列表
   */
  @GetMapping
  public ApiResponse<ThirdPartyListVO> list(
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String type) {
    return ApiResponse.success(thirdPartyService.list(keyword, type));
  }

  /**
   * 保存第三方配置。
   *
   * @param id         配置 id
   * @param request    配置请求
   * @param operatorId 当前登录用户 id
   * @return 保存后的配置
   */
  @PutMapping("/{id}")
  public ApiResponse<ThirdPartyVO> update(@PathVariable long id,
      @Valid @RequestBody ThirdPartyRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(thirdPartyService.update(id, request, operatorId));
  }

  /**
   * 测试连接。
   *
   * @param id 配置 id
   * @return 测试结果
   */
  @PostMapping("/{id}/test")
  public ApiResponse<ThirdPartyTestVO> test(@PathVariable long id) {
    return ApiResponse.success(thirdPartyService.test(id));
  }
}
