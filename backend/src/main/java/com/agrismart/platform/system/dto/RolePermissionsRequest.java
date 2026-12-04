package com.agrismart.platform.system.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * 角色权限保存请求。
 *
 * <p>对应接口设计报告 5.14：perms 为菜单权限标识集合，如 device、farm:tasks。</p>
 */
public record RolePermissionsRequest(
    @NotNull(message = "权限列表不能为空")
    List<String> perms
) {
}
