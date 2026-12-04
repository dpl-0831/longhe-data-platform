package com.agrismart.platform.system.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.system.dto.UserCreateRequest;
import com.agrismart.platform.system.dto.UserStatusRequest;
import com.agrismart.platform.system.dto.UserUpdateRequest;
import com.agrismart.platform.system.service.SystemUserService;
import com.agrismart.platform.system.vo.ResetPasswordVO;
import com.agrismart.platform.system.vo.UserListVO;
import com.agrismart.platform.system.vo.UserVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
 * 系统用户管理接口。
 *
 * <p>对应接口设计报告 5.13、5.32：用户列表、新增、编辑、启停与重置密码。</p>
 */
@RestController
@RequestMapping("/v1/system/users")
public class SystemUserController {

  private final SystemUserService userService;

  public SystemUserController(SystemUserService userService) {
    this.userService = userService;
  }

  /**
   * 用户列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param keyword 用户名或姓名关键字，可为空
   * @param status  启用状态，可为空
   * @return 用户列表
   */
  @GetMapping
  public ApiResponse<UserListVO> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String status) {
    return ApiResponse.success(userService.list(page, size, keyword, status));
  }

  /**
   * 新增用户。
   *
   * @param request    新增请求
   * @param operatorId 当前登录用户 id
   * @return 新增后的用户信息
   */
  @PostMapping
  public ApiResponse<UserVO> create(@Valid @RequestBody UserCreateRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(userService.create(request, operatorId));
  }

  /**
   * 编辑用户。
   *
   * @param id         用户 id
   * @param request    编辑请求
   * @param operatorId 当前登录用户 id
   * @return 编辑后的用户信息
   */
  @PutMapping("/{id}")
  public ApiResponse<UserVO> update(@PathVariable long id,
      @Valid @RequestBody UserUpdateRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(userService.update(id, request, operatorId));
  }

  /**
   * 启用或停用用户。
   *
   * @param id         用户 id
   * @param request    启停请求
   * @param operatorId 当前登录用户 id
   * @return 更新后的用户信息
   */
  @PutMapping("/{id}/status")
  public ApiResponse<UserVO> updateStatus(@PathVariable long id,
      @Valid @RequestBody UserStatusRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(userService.updateStatus(id, request, operatorId));
  }

  /**
   * 重置密码。
   *
   * @param id         用户 id
   * @param operatorId 当前登录用户 id
   * @return 临时密码
   */
  @PostMapping("/{id}/reset-password")
  public ApiResponse<ResetPasswordVO> resetPassword(@PathVariable long id,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(userService.resetPassword(id, operatorId));
  }
}
