package com.agrismart.platform.system.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.system.dto.RolePermissionsRequest;
import com.agrismart.platform.system.service.SystemRoleService;
import com.agrismart.platform.system.vo.RoleListVO;
import com.agrismart.platform.system.vo.RolePermissionsVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 角色管理接口。
 *
 * <p>对应接口设计报告 5.14、5.31。</p>
 */
@RestController
@RequestMapping("/v1/system/roles")
public class SystemRoleController {

  private final SystemRoleService roleService;

  public SystemRoleController(SystemRoleService roleService) {
    this.roleService = roleService;
  }

  /**
   * 角色列表。
   *
   * @return 角色列表
   */
  @GetMapping
  public ApiResponse<RoleListVO> list() {
    return ApiResponse.success(roleService.list());
  }

  /**
   * 保存角色菜单权限。
   *
   * @param id         角色 id
   * @param request    权限请求
   * @param operatorId 当前登录用户 id
   * @return 保存后的权限
   */
  @PutMapping("/{id}/permissions")
  public ApiResponse<RolePermissionsVO> savePermissions(@PathVariable long id,
      @Valid @RequestBody RolePermissionsRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(roleService.savePermissions(id, request, operatorId));
  }
}
